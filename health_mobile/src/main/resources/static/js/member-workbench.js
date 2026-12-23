(function () {
    if (window.__memberWorkbenchInstalled) return;
    window.__memberWorkbenchInstalled = true;

    var workbenchAssetVersion = '20261223v5';

    function ensureWorkbenchStylesheet() {
        var targetHref = '/css/member-workbench.css?v=' + workbenchAssetVersion;
        var link = document.querySelector('link[rel="stylesheet"][href*="member-workbench.css"]');
        if (link) {
            if (link.getAttribute('href') !== targetHref) link.setAttribute('href', targetHref);
            return;
        }
        link = document.createElement('link');
        link.rel = 'stylesheet';
        link.href = targetHref;
        document.head.appendChild(link);
    }

    function enhancePageAccessibility() {
        if (!document.documentElement.getAttribute('lang')) {
            document.documentElement.setAttribute('lang', 'zh-CN');
        }
        var imgs = document.querySelectorAll('img');
        for (var i = 0; i < imgs.length; i++) {
            if (!imgs[i].getAttribute('loading')) imgs[i].setAttribute('loading', 'lazy');
            if (!imgs[i].hasAttribute('alt')) imgs[i].setAttribute('alt', '');
        }
    }

    ensureWorkbenchStylesheet();

    var path = (window.location.pathname || '').split('/').pop() || 'index.html';
    if (path === 'login.html') {
        enhancePageAccessibility();
        return;
    }

    var configs = {
        'index.html': { title: '智康健康', nav: 'home', isTabRoot: true },
        'ai_assistant.html': { title: 'AI 健康助手', nav: 'assistant', isTabRoot: true },
        'health_report_list.html': { title: '体检报告', nav: 'report', isTabRoot: true },
        'health_report_detail.html': { title: '报告详情', nav: 'report' },
        'health_report_trend.html': { title: '指标趋势', nav: 'report' },
        'health_report_pdf.html': { title: '报告 PDF', nav: 'report' },
        'health-record.html': { title: '健康档案', nav: 'report' },
        'health-recordDetail.html': { title: '档案详情', nav: 'report' },
        'orderList.html': { title: '我的预约', nav: 'order' },
        'orderInfo.html': { title: '预约体检', nav: 'order' },
        'orderNotice.html': { title: '预约须知', nav: 'order' },
        'orderSuccess.html': { title: '预约成功', nav: 'order' },
        'order_detail.html': { title: '预约详情', nav: 'order' },
        'member_order_detail.html': { title: '订单详情', nav: 'order' },
        'member_detail.html': { title: '个人中心', nav: 'profile', isTabRoot: true },
        'editPassword.html': { title: '修改密码', nav: 'profile' },
        'family_manage.html': { title: '家属管理', nav: 'profile' },
        'family_report_list.html': { title: '家属报告', nav: 'profile' },
        'message_center.html': { title: '消息中心', nav: 'assistant' },
        'consult_center.html': { title: '健康师沟通', nav: 'assistant' },
        'favorite_list.html': { title: '我的收藏', nav: 'profile' },
        'intervention_plan.html': { title: '健康计划', nav: 'assistant' },
        'checkitem_mobile.html': { title: '补充检查项', nav: 'order' },
        'mycheckitem_mobile.html': { title: '已选检查项', nav: 'order' },
        'checkrecord_list.html': { title: '检查记录', nav: 'report' },
        'setmeal.html': { title: '体检套餐', nav: 'order', isTabRoot: true },
        'setmeal_detail.html': { title: '套餐详情', nav: 'order' },
        'setmealstatic.html': { title: '精选套餐', nav: 'order' },
        'map.html': { title: '体检机构', nav: 'order' },
        'health-information.html': { title: '健康科普', nav: 'home' },
        'health-informationDetail.html': { title: '科普详情', nav: 'home' }
    };

    var config = configs[path] || { title: document.title || '健康服务', nav: 'home' };
    var navGroup = config.nav || 'home';

    /* Duotone Layered SVG Icons (Apple Health / Arco refinement) */
    var ICONS = {
        brand: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M22 12h-4l-3 9L9 3l-3 9H2"></path></svg>',
        back: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"></polyline></svg>',
        home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path class="duotone-fill" d="M3 10.5L12 3l9 7.5V20a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 20v-9.5z" fill="transparent"></path><path d="M9 21.5V13.5h6v8"></path></svg>',
        report: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path class="duotone-fill" d="M14 2H6.5A1.5 1.5 0 0 0 5 3.5v17A1.5 1.5 0 0 0 6.5 22h11a1.5 1.5 0 0 0 1.5-1.5V7L14 2z" fill="transparent"></path><polyline points="14 2 14 7 19 7"></polyline><line x1="8.5" y1="13" x2="15.5" y2="13"></line><line x1="8.5" y1="17" x2="13" y2="17"></line></svg>',
        order: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect class="duotone-fill" x="3" y="4.5" width="18" height="17" rx="2.5" fill="transparent"></rect><line x1="16" y1="2.5" x2="16" y2="6.5"></line><line x1="8" y1="2.5" x2="8" y2="6.5"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>',
        assistant: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path class="duotone-fill" d="M12 2.5L14.7 9.1L21.5 11.5L14.7 13.9L12 20.5L9.3 13.9L2.5 11.5L9.3 9.1L12 2.5Z" fill="transparent"></path></svg>',
        profile: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle class="duotone-fill" cx="12" cy="7.5" r="4" fill="transparent"></circle><path class="duotone-fill" d="M4.5 20.5a7.5 7.5 0 0 1 15 0" fill="transparent"></path></svg>'
    };

    var TABS = [
        { id: 'home', label: '首页', href: '/pages/index.html', icon: ICONS.home },
        { id: 'report', label: '报告', href: '/pages/health_report_list.html', icon: ICONS.report },
        { id: 'order', label: '预约', href: '/pages/setmeal.html', icon: ICONS.order },
        { id: 'assistant', label: 'AI助手', href: '/pages/ai_assistant.html', icon: ICONS.assistant },
        { id: 'profile', label: '我的', href: '/pages/member_detail.html', icon: ICONS.profile }
    ];

    function getContextAction() {
        if (path === 'index.html') return { label: '消息中心', href: '/pages/message_center.html' };
        if (path === 'ai_assistant.html') return { label: '找健康师', href: '/pages/consult_center.html' };
        if (navGroup === 'order' && path !== 'orderList.html') return { label: '我的预约', href: '/pages/orderList.html' };
        if (navGroup === 'report' && path !== 'health_report_trend.html') return { label: '指标趋势', href: '/pages/health_report_trend.html' };
        if (navGroup === 'profile' && path !== 'family_manage.html') return { label: '家属档案', href: '/pages/family_manage.html' };
        return { label: '返回首页', href: '/pages/index.html' };
    }

    document.body.classList.add('wb-shell-active');

    if (window.axios && !window.__memberWorkbenchAxiosBound) {
        window.__memberWorkbenchAxiosBound = true;
        axios.interceptors.response.use(function (r) { return r; }, function (err) {
            if (err && err.response && err.response.status === 401) {
                window.location.href = '/pages/login.html';
            }
            return Promise.reject(err);
        });
    }

    function buildTopBar() {
        var ctx = getContextAction();
        var bar = document.createElement('header');
        bar.className = 'wb-system-bar';
        bar.setAttribute('role', 'banner');
        var topLinks = TABS.map(function (t) {
            var active = navGroup === t.id;
            return '<a class="wb-top-link' + (active ? ' is-active' : '') + '"' + (active ? ' aria-current="page"' : '') + ' href="' + t.href + '">' +
                '<span style="width:16px;height:16px;display:inline-flex;" aria-hidden="true">' + t.icon + '</span>' +
                '<span>' + t.label + '</span></a>';
        }).join('');

        bar.innerHTML = '' +
            '<div class="wb-bar-inner">' +
                '<div style="display:flex;align-items:center;gap:8px;min-width:0;">' +
                    '<button type="button" class="wb-back-btn' + (config.isTabRoot ? '' : ' is-visible') + '" aria-label="返回上一页" onclick="history.length>1?history.back():location.href=\'/pages/index.html\'">' + ICONS.back + '</button>' +
                    '<a class="wb-brand" href="/pages/index.html">' +
                        '<span class="wb-brand-mark' + (config.isTabRoot ? '' : ' hide-on-subpage') + '" aria-hidden="true">' + ICONS.brand + '</span>' +
                        '<span class="wb-brand-copy"><strong>' + config.title + '</strong></span>' +
                    '</a>' +
                '</div>' +
                '<nav class="wb-top-links" aria-label="主导航">' + topLinks + '</nav>' +
                '<a class="wb-action-pill" href="' + ctx.href + '">' + ctx.label + '</a>' +
            '</div>';
        return bar;
    }

    function buildBottomNav() {
        var nav = document.createElement('nav');
        nav.className = 'wb-bottom-nav';
        nav.setAttribute('aria-label', '底部主导航');
        nav.innerHTML = TABS.map(function (t) {
            var active = navGroup === t.id;
            return '<a class="wb-bottom-link' + (active ? ' is-active' : '') + '"' + (active ? ' aria-current="page"' : '') + ' href="' + t.href + '">' +
                '<span aria-hidden="true">' + t.icon + '</span>' +
                '<span>' + t.label + '</span></a>';
        }).join('');
        return nav;
    }

    var app = document.querySelector('#app') || document.querySelector('.app');
    if (!document.querySelector('.wb-system-bar')) {
        document.body.insertBefore(buildTopBar(), document.body.firstChild);
    }
    if (app && !document.body.classList.contains('wb-native-page') && !app.querySelector('.wb-page-intro') && !app.querySelector('.page-hero')) {
        var intro = document.createElement('div');
        intro.className = 'wb-page-intro';
        intro.innerHTML = '<h1>' + config.title + '</h1>';
        app.insertBefore(intro, app.firstChild);
    }
    if (!document.querySelector('.wb-bottom-nav')) {
        document.body.appendChild(buildBottomNav());
    }

    enhancePageAccessibility();
})();
