// ============================================================
// NEBULA CIPHER — Logique front-end
// ============================================================

const gd        = document.getElementById('gameData');
const GAME_ID   = gd ? gd.dataset.gameId   : null;
const CODE_SIZE = gd ? parseInt(gd.dataset.codeSize) : 4;
const STATUS    = gd ? gd.dataset.status   : 'IN_PROGRESS';
const CSRF_PARAM = gd ? gd.dataset.csrfParam : '_csrf';
const CSRF_TOKEN = gd ? gd.dataset.csrfToken : '';

// Table emoji côté JS — aucun passage par Java/Thymeleaf
const EMOJI_MAP = {
    'MOON':   '\uD83C\uDF19',
    'STAR':   '\u2B50',
    'PLANET': '\uD83E\uDE90',
    'COMET':  '\u2604',
    'GALAXY': '\uD83C\uDF0C',
    'UFO':    '\uD83D\uDEF8'
};

// currentCode = liste de {key, emoji}
let currentCode = [];

document.addEventListener('DOMContentLoaded', () => {
    buildPalette();
    if (STATUS !== 'IN_PROGRESS') return;
    renderSlots();
});

// -------------------------------------------------------
// Construire la palette dynamiquement en JS
// -------------------------------------------------------
function buildPalette() {
    const palette = document.getElementById('symbolPalette');
    if (!palette || typeof SYMBOL_KEYS === 'undefined') return;
    palette.innerHTML = '';
    SYMBOL_KEYS.forEach(key => {
        const emoji = EMOJI_MAP[key] || key;
        const name  = (typeof SYMBOL_NAMES !== 'undefined' && SYMBOL_NAMES[key]) ? SYMBOL_NAMES[key] : key;
        const div = document.createElement('div');
        div.className = 'palette-symbol';
        div.dataset.key = key;
        div.title = name;
        div.innerHTML = '<span class="palette-emoji">' + emoji + '</span>';
        div.addEventListener('click', () => addSymbol(key, emoji));
        palette.appendChild(div);
    });
}

// -------------------------------------------------------
// Afficher les slots
// -------------------------------------------------------
function renderSlots() {
    const c = document.getElementById('codeSlots');
    if (!c) return;
    c.innerHTML = '';
    for (let i = 0; i < CODE_SIZE; i++) {
        const slot = document.createElement('div');
        slot.classList.add('code-slot');
        slot.dataset.index = i;
        if (currentCode[i]) {
            const span = document.createElement('span');
            span.textContent = currentCode[i].emoji;
            slot.appendChild(span);
            slot.classList.add('filled');
        }
        slot.addEventListener('click', () => removeSymbol(i));
        c.appendChild(slot);
    }
    document.getElementById('submitBtn').disabled =
        currentCode.length !== CODE_SIZE;
}

function addSymbol(key, emoji) {
    if (currentCode.length >= CODE_SIZE) return;
    currentCode.push({key, emoji});
    renderSlots();
    const el = document.querySelector(`.palette-symbol[data-key="${key}"]`);
    if (el) {
        el.classList.add('pulse');
        setTimeout(() => el.classList.remove('pulse'), 300);
    }
}

function removeSymbol(i) {
    if (i < currentCode.length) {
        currentCode.splice(i, 1);
        renderSlots();
    }
}

function clearCode() {
    currentCode = [];
    renderSlots();
}

// -------------------------------------------------------
// Soumettre via AJAX
// -------------------------------------------------------
async function submitAttempt() {
    if (currentCode.length !== CODE_SIZE) return;

    const btn = document.getElementById('submitBtn');
    btn.disabled = true;
    btn.textContent = 'Transmission en cours...';

    try {
        const resp = await fetch('/game/attempt?' + CSRF_PARAM + '=' + encodeURIComponent(CSRF_TOKEN), {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-CSRF-TOKEN': CSRF_TOKEN
            },
            body: JSON.stringify({
                gameId:  GAME_ID,
                symbols: currentCode.map(s => s.key)
            })
        });

        const result = await resp.json();
        handleResult(result);

    } catch (err) {
        console.error(err);
        btn.disabled = false;
        btn.textContent = 'Envoyer le Signal';
        showToast('Erreur de transmission. Reessayez.', 'error');
    }
}

// -------------------------------------------------------
// Traiter le résultat
// -------------------------------------------------------
function handleResult(result) {
    if (result.error) { showToast(result.error, 'error'); return; }

    const fb = result.feedback;
    appendHistory(
        currentCode.map(s => s.emoji),
        result.attemptsUsed,
        fb.correctPosition,
        fb.wrongPosition
    );

    const used = document.getElementById('attemptsUsed');
    if (used) used.textContent = result.attemptsUsed;
    updateBar(result.attemptsUsed);

    currentCode = [];
    renderSlots();

    if (result.won) {
        const scoreEl = document.getElementById('playerScore');
        if (scoreEl) scoreEl.textContent =
            parseInt(scoreEl.textContent) + result.score;
        showOverlay('won', result.score, null);

    } else if (result.lost) {
        showOverlay('lost', null, result.secretEmojis);

    } else {
        const btn = document.getElementById('submitBtn');
        btn.disabled = false;
        btn.textContent = 'Envoyer le Signal';

        if (fb.correctPosition === CODE_SIZE - 1) {
            showToast('Presque ! ' + fb.correctPosition + ' signal(s) vert(s)', 'success');
        } else if (fb.correctPosition > 0 || fb.wrongPosition > 0) {
            showToast(fb.correctPosition + ' VERT  ' + fb.wrongPosition + ' JAUNE', 'info');
        } else {
            showToast('Aucun signal. Changez de combinaison.', 'warning');
        }
    }
}

// -------------------------------------------------------
// Historique
// -------------------------------------------------------
function appendHistory(emojis, num, correct, wrong) {
    const list = document.getElementById('historyList');
    if (!list) return;
    const empty = list.querySelector('.history-empty');
    if (empty) empty.remove();

    const div = document.createElement('div');
    div.classList.add('history-entry', 'new-entry');

    div.innerHTML =
      '<span class="attempt-number">#' + num + '</span>' +
      '<div class="attempt-symbols">' +
        emojis.map(e => '<span class="h-symbol">' + e + '</span>').join('') +
      '</div>' +
      '<div class="signals-row">' +
        '<span class="signal green-signal"></span>'.repeat(correct) +
        '<span class="signal yellow-signal"></span>'.repeat(wrong) +
      '</div>' +
      '<span class="signals-text">' + correct + ' VERT ' + wrong + ' JAUNE</span>';

    list.insertBefore(div, list.firstChild);
    setTimeout(() => div.classList.remove('new-entry'), 500);
}

// -------------------------------------------------------
// Overlay victoire / défaite
// -------------------------------------------------------
function showOverlay(type, score, secretEmojis) {
    const overlay = document.getElementById('overlay');
    const icon    = document.getElementById('overlayIcon');
    const title   = document.getElementById('overlayTitle');
    const msg     = document.getElementById('overlayMessage');
    const secret  = document.getElementById('overlaySecret');

    if (type === 'won') {
        icon.textContent  = 'VICTOIRE';
        title.textContent = 'Mission Accomplie !';
        msg.innerHTML     = 'Code dechiffre avec succes !<br><strong>+' + score + ' points</strong>';
        overlay.classList.add('win-overlay');
    } else {
        icon.textContent  = 'ECHEC';
        title.textContent = 'Mission Echouee';
        msg.textContent   = 'Toutes les tentatives epuisees.';
        if (secretEmojis && secretEmojis.length) {
            secret.innerHTML = 'Le code : ' +
                secretEmojis.map(e => '<span class="secret-sym">' + e + '</span>').join('');
            secret.classList.remove('hidden');
        }
        overlay.classList.add('lose-overlay');
    }

    overlay.classList.remove('hidden');
    const az = document.getElementById('attemptZone');
    if (az) az.style.display = 'none';
    setTimeout(() => overlay.classList.add('visible'), 10);
}

// -------------------------------------------------------
// Barre de progression
// -------------------------------------------------------
function updateBar(used) {
    const bar = document.querySelector('.bar-fill');
    if (!bar) return;
    const maxEl = document.querySelector('.attempts-bar span:last-child');
    const max   = maxEl ? parseInt(maxEl.textContent) : 10;
    const pct   = (used / max) * 100;
    bar.style.width = pct + '%';
    if (pct > 70) bar.classList.add('bar-danger');
}

// -------------------------------------------------------
// Toast notifications
// -------------------------------------------------------
function showToast(msg, type) {
    document.querySelectorAll('.toast').forEach(t => t.remove());
    const t = document.createElement('div');
    t.classList.add('toast', 'toast-' + type);
    t.textContent = msg;
    document.body.appendChild(t);
    setTimeout(() => t.classList.add('toast-show'), 10);
    setTimeout(() => {
        t.classList.remove('toast-show');
        setTimeout(() => t.remove(), 300);
    }, 3000);
}

