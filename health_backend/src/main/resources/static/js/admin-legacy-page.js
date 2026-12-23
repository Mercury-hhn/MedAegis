(function (win) {
    if (win.AdminLegacyPage) {
        return;
    }

    function defaultLegacyState() {
        return {
            loading: false,
            ready: false,
            noticeType: '',
            noticeTitle: '',
            noticeText: '',
            emptyTitle: '当前没有匹配数据',
            emptyText: '请调整筛选条件后重试，或切换到其他业务入口继续处理。',
            lastAction: '',
            lastDetail: ''
        };
    }

    win.AdminLegacyPage = {
        data: function () {
            return {
                legacy: defaultLegacyState()
            };
        },
        mounted: function () {
            if (document.documentElement && !document.documentElement.getAttribute('lang')) {
                document.documentElement.setAttribute('lang', 'zh-CN');
            }
            try {
                if (window.self !== window.top && document.body) {
                    document.body.classList.add('in-iframe');
                }
            } catch (e) {}
            var icons = document.querySelectorAll('i.fa');
            for (var i = 0; i < icons.length; i++) {
                if (!icons[i].hasAttribute('aria-hidden')) {
                    icons[i].setAttribute('aria-hidden', 'true');
                }
            }
        },
        computed: {
            legacyHasRows: function () {
                return Array.isArray(this.dataList) && this.dataList.length > 0;
            }
        },
        methods: {
            legacyStartLoading: function () {
                this.legacy.loading = true;
            },
            legacyFinishLoading: function () {
                this.legacy.loading = false;
                this.legacy.ready = true;
            },
            legacyClearNotice: function () {
                this.legacy.noticeType = '';
                this.legacy.noticeTitle = '';
                this.legacy.noticeText = '';
            },
            legacySetNotice: function (type, title, text) {
                this.legacy.noticeType = type || 'info';
                this.legacy.noticeTitle = title || '';
                this.legacy.noticeText = text || '';
            },
            legacySetError: function (text, title) {
                this.legacy.loading = false;
                this.legacy.ready = true;
                this.legacy.noticeType = 'error';
                this.legacy.noticeTitle = title || '当前页面未完成加载';
                this.legacy.noticeText = text || '请稍后重试。';
            },
            legacyHandleRequestError: function (error, title, text, forbiddenText) {
                var message = String(error || '');
                var isForbidden = message.indexOf('403') > -1;
                if (this.$message && this.$message.error) {
                    this.$message.error(isForbidden ? '无访问权限' : (text || '网络异常，请稍后重试。'));
                }
                this.legacySetNotice(
                    'error',
                    title || '当前页面未完成加载',
                    isForbidden ? (forbiddenText || '当前账号没有访问该页的权限。') : (text || '网络异常，请稍后重试。')
                );
            },
            legacySetEmpty: function (title, text) {
                this.legacy.emptyTitle = title || '当前没有匹配数据';
                this.legacy.emptyText = text || '请调整筛选条件后重试，或切换到其他业务入口继续处理。';
            },
            legacyRemember: function (action, detail) {
                this.legacy.lastAction = action || '';
                this.legacy.lastDetail = detail || '';
            }
        }
    };
})(window);
