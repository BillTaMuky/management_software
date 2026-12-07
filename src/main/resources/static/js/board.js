// Перетягування карток. Правил методології тут немає: усе перевіряє сервер.
(() => {
    const board = document.querySelector('.board[data-editable="true"]');
    if (!board) return;

    const api = board.dataset.api;
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const msg = document.getElementById('board-msg');

    let dragged = null, origin = null, originNext = null, dropped = false;

    board.addEventListener('dragstart', e => {
        const card = e.target.closest('.card');
        if (!card) return;
        dragged = card;
        origin = card.parentElement;
        originNext = card.nextElementSibling;
        dropped = false;
        card.classList.add('dragging');
        e.dataTransfer.effectAllowed = 'move';
        e.dataTransfer.setData('text/plain', card.dataset.taskId);
    });

    board.addEventListener('dragover', e => {
        const column = e.target.closest('.column');
        if (!column || !dragged) return;
        e.preventDefault();
        const list = column.querySelector('.cards');
        const after = cardBelow(list, e.clientY);
        if (after) list.insertBefore(dragged, after); else list.appendChild(dragged);
    });

    board.addEventListener('drop', async e => {
        const column = e.target.closest('.column');
        if (!column || !dragged) return;
        e.preventDefault();
        dropped = true;
        const card = dragged, from = origin, fromNext = originNext;
        const before = card.nextElementSibling;
        const body = {
            statusId: Number(column.dataset.statusId),
            position: [...card.parentElement.children].indexOf(card),
            beforeTaskId: before ? Number(before.dataset.taskId) : null
        };
        try {
            const res = await fetch(api + card.dataset.taskId + '/status', {
                method: 'PATCH',
                headers: {'Content-Type': 'application/json', [csrfHeader]: csrfToken},
                body: JSON.stringify(body)
            });
            const data = await res.json().catch(() => ({}));
            if (res.ok) {
                hideMessage();
                updateCounts(data.counts || {});
            } else {
                putBack(card, from, fromNext);
                showMessage(data.message || 'Не вдалося змінити статус (' + res.status + ')');
            }
        } catch (err) {
            putBack(card, from, fromNext);
            showMessage('Сервер недоступний, спробуйте ще раз');
        }
    });

    board.addEventListener('dragend', () => {
        if (!dragged) return;
        dragged.classList.remove('dragging');
        if (!dropped) putBack(dragged, origin, originNext);
        dragged = null;
    });

    function cardBelow(list, y) {
        const cards = [...list.querySelectorAll('.card:not(.dragging)')];
        return cards.find(c => {
            const box = c.getBoundingClientRect();
            return y < box.top + box.height / 2;
        });
    }

    function putBack(card, parent, next) {
        if (next && next.parentElement === parent) parent.insertBefore(card, next); else parent.appendChild(card);
        card.classList.remove('dragging');
        updateCounts({});
    }

    function updateCounts(serverCounts) {
        board.querySelectorAll('.column').forEach(col => {
            const counter = col.querySelector('.count');
            const wip = col.dataset.wip;
            const fromServer = serverCounts[col.dataset.statusId];
            const n = wip && fromServer !== undefined ? fromServer : col.querySelectorAll('.card').length;
            counter.textContent = wip ? n + ' / ' + wip : n;
            counter.classList.toggle('full', !!wip && n >= Number(wip));
        });
    }

    function showMessage(text) {
        msg.textContent = text;
        msg.classList.remove('hidden');
    }

    function hideMessage() {
        msg.classList.add('hidden');
    }
})();
