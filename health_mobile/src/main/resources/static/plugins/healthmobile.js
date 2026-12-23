//获取指定的URL参数值 http://localhost/pages/setmeal_detail.html?id=3&name=jack
function getUrlParam(paraName) {
    var url = document.location.toString();
    //alert(url);
    var arrObj = url.split("?");
    if (arrObj.length > 1) {
        var arrPara = arrObj[1].split("&");
        var arr;
        for (var i = 0; i < arrPara.length; i++) {
            arr = arrPara[i].split("=");
            if (arr != null && arr[0] == paraName) {
                return arr[1];
            }
        }
        return "";
    } else {
        return "";
    }
}

//获得当前日期，返回字符串
function getToday() {
    var today = new Date();
    var year = today.getFullYear();
    var month = today.getMonth() + 1;//0表示1月，1表示2月
    var day = today.getDate();
    return (year + "-" + month + "-" + day);
}

//获得指定日期后指定天数的日期
function getSpecifiedDate(date, days) {
    date.setDate(date.getDate() + days);//获取指定天之后的日期
    var year = date.getFullYear();
    var month = date.getMonth() + 1;
    var day = date.getDate();
    return (year + "-" + month + "-" + day);
}

function parseLocalDateValue(value) {
    if (!value) {
        return null;
    }
    if (Object.prototype.toString.call(value) === '[object Date]' && !isNaN(value.getTime())) {
        return value;
    }
    var text = String(value).trim();
    if (!text) {
        return null;
    }
    var normalized = text.replace(/([+-]\d{2})(\d{2})$/, '$1:$2');
    var date = new Date(normalized);
    if (!isNaN(date.getTime())) {
        return date;
    }
    if (/^\d{4}-\d{2}-\d{2}$/.test(text)) {
        date = new Date(text + 'T00:00:00');
        if (!isNaN(date.getTime())) {
            return date;
        }
    }
    return null;
}

function formatLocalDate(value, emptyText) {
    if (!value) {
        return emptyText === undefined ? '-' : emptyText;
    }
    var date = parseLocalDateValue(value);
    if (!date) {
        return String(value).substring(0, 10);
    }
    var month = String(date.getMonth() + 1).padStart(2, '0');
    var day = String(date.getDate()).padStart(2, '0');
    return date.getFullYear() + '-' + month + '-' + day;
}

function formatLocalDateTime(value, emptyText) {
    if (!value) {
        return emptyText === undefined ? '-' : emptyText;
    }
    var date = parseLocalDateValue(value);
    if (!date) {
        return String(value).replace('T', ' ').substring(0, 19);
    }
    var month = String(date.getMonth() + 1).padStart(2, '0');
    var day = String(date.getDate()).padStart(2, '0');
    var hours = String(date.getHours()).padStart(2, '0');
    var minutes = String(date.getMinutes()).padStart(2, '0');
    var seconds = String(date.getSeconds()).padStart(2, '0');
    return date.getFullYear() + '-' + month + '-' + day + ' ' + hours + ':' + minutes + ':' + seconds;
}

function normalizeReportStatus(status) {
    if (status == null) {
        return '';
    }
    var text = String(status).trim();
    if (!text) {
        return '';
    }
    var upper = text.toUpperCase();
    if (upper === 'RESENT' || text.indexOf('重发') >= 0 || text.indexOf('补发') >= 0) {
        return 'RESENT';
    }
    if (upper === 'PUBLISHED' || text.indexOf('发布') >= 0 || text.indexOf('出具') >= 0 || text.indexOf('完成') >= 0) {
        return 'PUBLISHED';
    }
    if (upper === 'GENERATED' || text.indexOf('生成') >= 0) {
        return 'GENERATED';
    }
    if (upper === 'INVALID' || text.indexOf('作废') >= 0 || text.indexOf('失效') >= 0) {
        return 'INVALID';
    }
    return upper;
}

function isPublishedReportStatus(status) {
    var normalized = normalizeReportStatus(status);
    return normalized === 'PUBLISHED' || normalized === 'RESENT';
}

function getReportStatusLabel(status, emptyText) {
    var normalized = normalizeReportStatus(status);
    if (normalized === 'GENERATED') {
        return '已生成';
    }
    if (normalized === 'PUBLISHED') {
        return '已发布';
    }
    if (normalized === 'RESENT') {
        return '已重发';
    }
    if (normalized === 'INVALID') {
        return '已作废';
    }
    if (status == null || String(status).trim() === '') {
        return emptyText === undefined ? '待出具' : emptyText;
    }
    return String(status).trim();
}

/**
 * 手机号校验
 1--以1为开头；
 2--第二位可为3,4,5,7,8,中的任意一位；
 3--最后以0-9的9个整数结尾。
 */
function checkTelephone(telephone) {
    var reg = /^[1][3,4,5,7,8][0-9]{9}$/;
    if (!reg.test(telephone)) {
        return false;
    } else {
        return true;
    }
}

/**
 * 电子邮箱校验
 */
function checkEmail(email) {
    var reg = /^[A-Za-z\d]+([-_.][A-Za-z\d]+)*@([A-Za-z\d]+[-.]){1,2}[A-Za-z\d]{2,5}$/g;
    if (!reg.test(email)) {
        return false;
    } else {
        return true;
    }
}

/**
 * 身份证号码校验
 * 身份证号码为15位或者18位，15位时全为数字，18位前17位为数字，最后一位是校验位，可能为数字或字符X
 */
function checkIdCard(idCard) {
    var reg = /^[1-9]\d{5}(18|19|20|(3\d))\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\d{3}[0-9Xx]$/;
    if (reg.test(idCard)) {
        return true;
    } else {
        return false;
    }
}

var clock = '';//定时器对象，用于页面30秒倒计时效果
var nums = 30;
var validateCodeButton;

//基于定时器实现30秒倒计时效果
function doLoop() {
    validateCodeButton.disabled = true;//将按钮置为不可点击
    nums--;
    if (nums > 0) {
        validateCodeButton.value = nums + '秒后重新获取';
    } else {
        clearInterval(clock); //清除js定时器
        validateCodeButton.disabled = false;
        validateCodeButton.value = '重新获取验证码';
        nums = 30; //重置时间
    }
}
