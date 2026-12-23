param(
    [string]$BackendBaseUrl = 'http://127.0.0.1:82',
    [string]$MobileBaseUrl = 'http://127.0.0.1:84',
    [string]$BackendUsername = 'admin',
    [string]$BackendPassword = '123456',
    [string]$MobileEmail = 'demo_member@health.test',
    [string]$MobilePassword = '123456'
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Add-Type -AssemblyName System.Net.Http

$script:Failures = New-Object System.Collections.Generic.List[string]

function Write-Step([string]$message) {
    Write-Host "[smoke-demo] $message"
}

function Add-Failure([string]$message) {
    $script:Failures.Add($message)
    Write-Warning $message
}

function Assert-Condition([bool]$condition, [string]$successMessage, [string]$failureMessage) {
    if ($condition) {
        Write-Step ("PASS " + $successMessage)
    } else {
        Add-Failure $failureMessage
    }
}

function Invoke-ApiJson {
    param(
        [Microsoft.PowerShell.Commands.WebRequestSession]$Session = $null,
        [hashtable]$Headers = @{},
        [string]$Method,
        [string]$Uri,
        [object]$Body = $null,
        [string]$ContentType = 'application/json;charset=UTF-8'
    )

    $invokeParams = @{
        Uri = $Uri
        Method = $Method
    }
    if ($null -ne $Session) {
        $invokeParams['WebSession'] = $Session
    }
    if ($Headers.Count -gt 0) {
        $invokeParams['Headers'] = $Headers
    }
    if ($null -ne $Body) {
        $invokeParams['Body'] = if ($Body -is [string]) { $Body } else { ($Body | ConvertTo-Json -Depth 10 -Compress) }
        $invokeParams['ContentType'] = $ContentType
    }
    return Invoke-RestMethod @invokeParams
}

function Get-ApiData([object]$Response) {
    if ($null -eq $Response) {
        throw 'Empty API response.'
    }
    if ($Response.PSObject.Properties.Name -contains 'flag') {
        if (-not $Response.flag) {
            $message = if ($Response.PSObject.Properties.Name -contains 'message') { [string]$Response.message } else { 'API returned failure.' }
            throw $message
        }
        if ($Response.PSObject.Properties.Name -contains 'data') {
            return $Response.data
        }
    }
    return $Response
}

function Test-ContainsText([object[]]$Items, [scriptblock]$Selector, [string]$Expected) {
    return [bool]($Items | Where-Object { (& $Selector $_) -like ("*" + $Expected + "*") } | Select-Object -First 1)
}

function New-BackendClient() {
    $cookieContainer = [System.Net.CookieContainer]::new()
    $handler = [System.Net.Http.HttpClientHandler]::new()
    $handler.AllowAutoRedirect = $false
    $handler.UseCookies = $true
    $handler.CookieContainer = $cookieContainer
    $client = [System.Net.Http.HttpClient]::new($handler)
    $pairs = [System.Collections.Generic.List[System.Collections.Generic.KeyValuePair[string,string]]]::new()
    $pairs.Add([System.Collections.Generic.KeyValuePair[string,string]]::new('username', $BackendUsername))
    $pairs.Add([System.Collections.Generic.KeyValuePair[string,string]]::new('password', $BackendPassword))
    $content = [System.Net.Http.FormUrlEncodedContent]::new($pairs)
    $response = $client.PostAsync(($BackendBaseUrl.TrimEnd('/') + '/login.do'), $content).GetAwaiter().GetResult()
    if (($null -eq $response) -or (($response.StatusCode.value__ -ne 302) -and ($response.StatusCode.value__ -ne 200))) {
        $client.Dispose()
        $handler.Dispose()
        throw ('backend login returned unexpected status: ' + [int]$response.StatusCode.value__)
    }
    $cookieHeader = (($cookieContainer.GetCookies([Uri]$BackendBaseUrl) | ForEach-Object { '{0}={1}' -f $_.Name, $_.Value }) -join '; ')
    Assert-Condition ($cookieHeader -like '*HB_ADMIN_SESSION=*') 'backend admin login succeeded' 'backend admin login failed: HB_ADMIN_SESSION cookie not found'
    return @{
        Client = $client
        Handler = $handler
    }
}

function Invoke-BackendJson {
    param(
        [System.Net.Http.HttpClient]$Client,
        [string]$Method,
        [string]$Uri,
        [object]$Body = $null
    )

    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), $Uri)
    if ($null -ne $Body) {
        $json = if ($Body -is [string]) { $Body } else { ($Body | ConvertTo-Json -Depth 10 -Compress) }
        $request.Content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, 'application/json')
    }
    $response = $Client.SendAsync($request).GetAwaiter().GetResult()
    $rawContent = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    if (-not $response.IsSuccessStatusCode) {
        throw ("backend request failed ({0}): {1}" -f [int]$response.StatusCode.value__, $rawContent)
    }
    return ($rawContent | ConvertFrom-Json)
}

function Login-Mobile([Microsoft.PowerShell.Commands.WebRequestSession]$Session) {
    $response = Invoke-ApiJson -Session $Session -Method 'POST' -Uri ($MobileBaseUrl.TrimEnd('/') + '/member/login4EmailAndPwd') -Body @{
        email = $MobileEmail
        password = $MobilePassword
    }
    $null = Get-ApiData -Response $response
    $cookieNames = @($Session.Cookies.GetCookies($MobileBaseUrl) | Select-Object -ExpandProperty Name)
    Assert-Condition ($cookieNames -contains 'login_member_emailandpwd') 'mobile member login succeeded' 'mobile member login failed: login_member_emailandpwd cookie not found'
}

function Invoke-PdfCheck([Microsoft.PowerShell.Commands.WebRequestSession]$Session, [string]$Uri, [string]$Label) {
    try {
        $response = Invoke-WebRequest -Uri $Uri -Method Get -WebSession $Session -UseBasicParsing
        $contentType = [string]$response.Headers['Content-Type']
        Assert-Condition ($response.StatusCode -eq 200 -and ($contentType -like 'application/pdf*')) $Label ($Label + (' failed (status={0}, contentType={1})' -f [int]$response.StatusCode, $contentType))
    } catch {
        Add-Failure ($Label + ': ' + $_.Exception.Message)
    }
}

$backendRuntime = New-BackendClient
$backendClient = $backendRuntime.Client
$backendHandler = $backendRuntime.Handler
$mobileSession = New-Object Microsoft.PowerShell.Commands.WebRequestSession

$peopleClassPage = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'POST' -Uri ($BackendBaseUrl.TrimEnd('/') + '/peopleclass/findPage') -Body @{
    currentPage = 1
    pageSize = 10
    queryString = ''
})
$peopleClassTotal = 0
$peopleClassRows = @()
if (($null -ne $peopleClassPage) -and ($peopleClassPage.PSObject.Properties.Name -contains 'total')) {
    $peopleClassTotal = [int]$peopleClassPage.total
}
if (($null -ne $peopleClassPage) -and ($peopleClassPage.PSObject.Properties.Name -contains 'rows')) {
    $peopleClassRows = @($peopleClassPage.rows)
}
Assert-Condition ($peopleClassTotal -ge 1) 'people class pagination returns rows' 'people class pagination returned no rows'
Assert-Condition ([bool]($peopleClassRows | Where-Object { $_.memberId -eq 151 -and $null -ne $_.recordId } | Select-Object -First 1)) 'people class pagination exposes seeded member rows' 'people class pagination did not expose the seeded people-class rows'

$peopleClassDetail = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/peopleclass/findById?memberId=82'))
Assert-Condition ($peopleClassDetail.memberId -eq 82) 'people class detail resolves demo member' 'people class detail did not return member 82'

$departments = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/resource/department/all'))
Assert-Condition ($departments.Count -ge 3) 'resource departments loaded' 'resource departments list is incomplete'
$manageDepartment = $departments | Where-Object { $_.id -eq 1 } | Select-Object -First 1
Assert-Condition ($null -ne $manageDepartment) 'seeded management department present' 'seeded management department is missing'

$doctorsPage = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + "/resource/doctor/list?page=1&pageSize=20&departmentId=$($manageDepartment.id)"))
$doctorRows = @($doctorsPage.rows)
Assert-Condition ($doctorRows.Count -ge 3) 'resource doctor page loaded' 'resource doctor page is missing expected rows'
Assert-Condition ([bool]($doctorRows | Where-Object { $_.id -eq 8 -and $_.status -eq 'INACTIVE' } | Select-Object -First 1)) 'inactive doctor sample present' 'inactive doctor sample is missing'

$schedulePage = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/resource/schedule/list?page=1&pageSize=20&startDate=2026-03-21&endDate=2026-03-25'))
$scheduleRows = @($schedulePage.rows)
Assert-Condition ($scheduleRows.Count -ge 10) 'resource schedules loaded' 'resource schedule page is missing seeded rows'
Assert-Condition ([bool]($scheduleRows | Where-Object { $_.departmentId -eq 2 -and $_.capacity -ge 24 } | Select-Object -First 1)) 'resource schedules include high-capacity lab slots' 'resource schedules did not include expected lab capacity samples'

$templatePage = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/notification/template/list?page=1&pageSize=20'))
$templateRows = @($templatePage.rows)
Assert-Condition ($templateRows.Count -ge 7) 'notification templates loaded' 'notification templates list is incomplete'
Assert-Condition ([bool]($templateRows | Where-Object { $_.code -eq 'FOLLOWUP_REMINDER_DISABLED' -and $_.enabled -eq 0 } | Select-Object -First 1)) 'disabled notification template present' 'disabled notification template sample is missing'

$logPage = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/notification/log/list?page=1&pageSize=20&memberId=82'))
$logRows = @($logPage.rows)
Assert-Condition ($logRows.Count -ge 10) 'notification logs loaded' 'notification log list is missing expected seeded rows'
Assert-Condition ([bool]($logRows | Where-Object { $_.templateCode -eq 'REPORT_READY' -and $_.status -eq 'FAILED' } | Select-Object -First 1)) 'notification logs include failed email sample' 'notification logs did not expose the failed email sample'

$backendReports = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/report/health/list?memberId=82&startDate=2025-11-01&endDate=2026-03-31'))
$backendReportRows = @($backendReports)
Assert-Condition ($backendReportRows.Count -ge 5) 'backend report timeline loaded' 'backend report timeline is missing seeded reports'
Assert-Condition ([bool]($backendReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-FAM-20260218-8201' } | Select-Object -First 1)) 'backend report timeline includes family report' 'backend report timeline is missing the family report sample'
$janReport = $backendReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20260116-82' } | Select-Object -First 1
$febReport = $backendReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20260220-82' } | Select-Object -First 1
Assert-Condition (($null -ne $janReport) -and ($null -ne $febReport)) 'backend report timeline includes Jan/Feb demo reports' 'backend report timeline is missing Jan or Feb demo reports'

$accessLogs = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + "/report/health/accessLogs?reportId=$($janReport.id)"))
Assert-Condition (@($accessLogs).Count -ge 3) 'backend report access logs loaded' 'backend report access logs are incomplete'
Assert-Condition ([bool](@($accessLogs) | Where-Object { $_.action -eq 'SHARE' -and $_.channel -eq 'MOBILE' } | Select-Object -First 1)) 'backend report access logs include mobile share sample' 'backend report access logs are missing the mobile share sample'

$backendInterpretation = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + "/report/interpretation/detail?reportId=$($janReport.id)"))
Assert-Condition ([string]::IsNullOrWhiteSpace([string]$backendInterpretation.interpretation.content) -eq $false) 'backend report interpretation loaded' 'backend report interpretation detail is missing'
Assert-Condition (@($backendInterpretation.replies).Count -ge 2) 'backend report interpretation replies loaded' 'backend report interpretation replies are missing'

$managerSessions = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + '/consult/manager/sessions'))
$urgentSession = @($managerSessions) | Where-Object { $_.ticketNo -eq 'CS202603210082U' } | Select-Object -First 1
Assert-Condition ($null -ne $urgentSession) 'backend consult sessions include urgent sample' 'backend consult sessions are missing the urgent sample'

$managerMessages = Get-ApiData -Response (Invoke-BackendJson -Client $backendClient -Method 'GET' -Uri ($BackendBaseUrl.TrimEnd('/') + "/consult/messages?sessionId=$($urgentSession.id)"))
Assert-Condition (@($managerMessages).Count -ge 4) 'backend consult message thread loaded' 'backend consult message thread is incomplete'
Assert-Condition ((@($managerMessages) | Where-Object { $_.senderRole -eq 'MANAGER' }).Count -ge 2) 'backend consult thread includes manager guidance' 'backend consult thread is missing the seeded manager guidance messages'

Login-Mobile -Session $mobileSession

$mobileReports = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/health_report/myList?startDate=2025-11-01&endDate=2026-03-31'))
$mobileReportRows = @($mobileReports)
Assert-Condition ($mobileReportRows.Count -ge 5) 'mobile report timeline loaded' 'mobile report timeline is missing seeded reports'
Assert-Condition ([bool]($mobileReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20251122-82' -and $_.abnormalCount -eq 3 } | Select-Object -First 1)) 'mobile report timeline exposes baseline report sample' 'mobile report timeline is missing the baseline report sample'
Assert-Condition ([bool]($mobileReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20260220-82' -and $_.abnormalCount -eq 1 } | Select-Object -First 1)) 'mobile report timeline exposes latest improved report' 'mobile report timeline is missing the latest improved report'

$mobileJanReport = $mobileReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20260116-82' } | Select-Object -First 1
$mobileFebReport = $mobileReportRows | Where-Object { $_.reportNo -eq 'HB-RPT-DEMO-20260220-82' } | Select-Object -First 1

$indicatorTrend = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/health_report/indicatorTrend?indicatorCode=TC&patientIdCard=123456789000999999&startDate=2025-11-01&endDate=2026-02-28'))
$indicatorRows = @($indicatorTrend | Sort-Object reportDate)
Assert-Condition ($indicatorRows.Count -ge 2) 'mobile indicator trend loaded' 'mobile indicator trend did not return enough points'
if ($indicatorRows.Count -ge 2) {
    $firstValue = [double]$indicatorRows[0].valueNum
    $lastValue = [double]$indicatorRows[$indicatorRows.Count - 1].valueNum
    Assert-Condition ($lastValue -lt $firstValue) 'mobile indicator trend shows cholesterol improvement' 'mobile indicator trend did not show the expected cholesterol improvement'
}

$familyList = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/member_family/myList'))
$familyRows = @($familyList)
Assert-Condition ($familyRows.Count -ge 2) 'mobile family list loaded' 'mobile family list is missing seeded family members'
$spouse = $familyRows | Where-Object { $_.phone -eq '13981880026' } | Select-Object -First 1
Assert-Condition ($null -ne $spouse) 'mobile family list includes spouse sample' 'mobile family list is missing the spouse sample'

$familyReports = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + "/member_family/reportList?familyId=$($spouse.id)"))
Assert-Condition ([bool](@($familyReports) | Where-Object { $_.reportNo -eq 'HB-RPT-FAM-20260218-8201' } | Select-Object -First 1)) 'mobile family report list includes family report' 'mobile family report list is missing the family report sample'

$favoriteRows = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/favorite/myList')))
Assert-Condition ($favoriteRows.Count -ge 2) 'mobile favorite list loaded' 'mobile favorite list is missing seeded favorites'
Assert-Condition ([bool]($favoriteRows | Where-Object { $_.setmealId -eq 12 } | Select-Object -First 1)) 'mobile favorite list includes core setmeal sample' 'mobile favorite list is missing the core setmeal sample'

$recommendRows = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/favorite/recommend?limit=5')))
Assert-Condition ($recommendRows.Count -ge 1) 'mobile favorite recommendations loaded' 'mobile favorite recommendations did not return data'

$latestPlan = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/intervention_plan/latest'))
Assert-Condition ($latestPlan.versionNo -eq 2 -and $latestPlan.status -eq 'ACTIVE') 'mobile latest intervention plan loaded' 'mobile latest intervention plan did not return the upgraded active plan'

$planHistory = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/intervention_plan/history')))
Assert-Condition ($planHistory.Count -ge 2) 'mobile intervention plan history loaded' 'mobile intervention plan history is incomplete'
Assert-Condition ([bool]($planHistory | Where-Object { $_.versionNo -eq 1 } | Select-Object -First 1)) 'mobile intervention plan history includes version 1' 'mobile intervention plan history is missing version 1'

$messagePage = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ("{0}/message/myList?page=1&pageSize=20&onlyUnread=true" -f $MobileBaseUrl.TrimEnd('/')))
$messageRows = @($messagePage.rows)
Assert-Condition ($messagePage.total -ge 10) 'mobile unread message list loaded' 'mobile unread message list is missing seeded messages'
Assert-Condition ([bool]($messageRows | Where-Object { $_.category -eq 'REPORT' } | Select-Object -First 1)) 'mobile unread message list includes report notification' 'mobile unread message list is missing the report notification sample'
Assert-Condition ([bool]($messageRows | Where-Object { $_.category -eq 'ORDER' } | Select-Object -First 1)) 'mobile unread message list includes order notification' 'mobile unread message list is missing the order notification sample'

$unreadCount = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/message/unreadCount'))
Assert-Condition ([int]$unreadCount -ge 10) 'mobile unread count matches seeded notifications' 'mobile unread count is lower than expected'

$mobileSessions = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/consult/mySessions')))
$mobileUrgentSession = $mobileSessions | Where-Object { $_.ticketNo -eq 'CS202603210082U' } | Select-Object -First 1
Assert-Condition ($null -ne $mobileUrgentSession) 'mobile consult sessions include urgent sample' 'mobile consult sessions are missing the urgent sample'

$mobileConsultMessages = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + "/consult/messages?sessionId=$($mobileUrgentSession.id)")))
Assert-Condition ($mobileConsultMessages.Count -ge 4) 'mobile consult message thread loaded' 'mobile consult message thread is incomplete'
Assert-Condition ((@($mobileConsultMessages) | Where-Object { $_.senderRole -eq 'MANAGER' }).Count -ge 2) 'mobile consult thread includes manager guidance' 'mobile consult thread is missing the seeded manager guidance messages'

$orderRows = @(Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + '/order/findAll4OrderAndSetmeal')))
Assert-Condition ($orderRows.Count -ge 5) 'mobile order timeline loaded' 'mobile order timeline is missing seeded orders'
Assert-Condition ([bool]($orderRows | Where-Object { $_.appointmentCode -eq 'TJ20260406082C' } | Select-Object -First 1)) 'mobile order timeline includes canceled order sample' 'mobile order timeline is missing the canceled order sample'

$mobileInterpretation = Get-ApiData -Response (Invoke-ApiJson -Session $mobileSession -Method 'GET' -Uri ($MobileBaseUrl.TrimEnd('/') + "/report_interpretation/detail?reportId=$($mobileFebReport.id)"))
Assert-Condition ([string]::IsNullOrWhiteSpace([string]$mobileInterpretation.interpretation.content) -eq $false) 'mobile report interpretation loaded' 'mobile report interpretation detail is missing'
Assert-Condition (@($mobileInterpretation.replies).Count -ge 2) 'mobile report interpretation replies loaded' 'mobile report interpretation replies are missing'

Invoke-PdfCheck -Session $mobileSession -Uri ($MobileBaseUrl.TrimEnd('/') + "/health_report/pdf?reportId=$($mobileFebReport.id)") -Label 'mobile report PDF export returns application/pdf'

if ($null -ne $backendClient) {
    $backendClient.Dispose()
}
if ($null -ne $backendHandler) {
    $backendHandler.Dispose()
}

if ($script:Failures.Count -gt 0) {
    Write-Host ''
    Write-Host 'Smoke failures:'
    foreach ($failure in $script:Failures) {
        Write-Host ('- ' + $failure)
    }
    exit 1
}

Write-Step 'Realistic demo smoke passed.'
