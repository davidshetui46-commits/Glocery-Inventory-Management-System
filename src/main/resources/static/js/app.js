document.addEventListener('DOMContentLoaded', function () {
    function scheduleHide(el) {
        if (!el || el.__hideScheduled) return;
        var text = (el.textContent || '').trim();
        if (!text) return;
        el.__hideScheduled = true;
        setTimeout(function () {
            el.style.transition = 'opacity 0.4s ease';
            el.style.opacity = '0';
            setTimeout(function () {
                if (el.parentNode) {
                    el.parentNode.removeChild(el);
                }
            }, 400);
        }, 2000);
    }

    function scan(root) {
        var scope = root && root.querySelectorAll ? root : document;
        var nodes = scope.querySelectorAll('.msg-success, .message.success');
        Array.prototype.forEach.call(nodes, scheduleHide);
        if (root && root.matches && (root.matches('.msg-success') || root.matches('.message.success'))) {
            scheduleHide(root);
        }
    }

    scan(document);

    if (document.body && window.MutationObserver) {
        var observer = new MutationObserver(function (mutations) {
            mutations.forEach(function (mutation) {
                if (mutation.type === 'attributes') {
                    scan(mutation.target);
                    return;
                }
                Array.prototype.forEach.call(mutation.addedNodes, function (node) {
                    if (node.nodeType !== 1) return;
                    scan(node);
                });
            });
        });
        observer.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class', 'style'] });
    }
});
