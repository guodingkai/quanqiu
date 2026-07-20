const roller = document.getElementById('roller');
const prizeTitle = document.getElementById('prize-title');
const prizeSubtitle = document.getElementById('prize-subtitle');
const winnersPanel = document.getElementById('winners-panel');
const winnersList = document.getElementById('winners-list');
const statusText = document.getElementById('status-text');
const fullscreenBtn = document.getElementById('fullscreen-btn');
const confettiCanvas = document.getElementById('confetti-canvas');

let rolling = false;
let rollInterval = null;
let currentPool = [];

function updatePool() {
  currentPool = getEligibleParticipants(true);
  if (currentPool.length === 0) currentPool = getData().participants;
}

function startRolling(names) {
  rolling = true;
  winnersPanel.classList.add('hidden');
  updateStatus('正在抽奖...');
  rollInterval = setInterval(() => {
    const p = names[Math.floor(Math.random() * names.length)];
    roller.textContent = p ? p.name : '???';
  }, 60);
}

function stopRolling(winners, prizeName) {
  clearInterval(rollInterval);
  rolling = false;
  roller.textContent = '恭喜中奖！';
  prizeTitle.textContent = prizeName;
  prizeSubtitle.textContent = `本轮抽出 ${winners.length} 人`;
  winnersList.innerHTML = '';
  winners.forEach((w, i) => {
    const div = document.createElement('div');
    div.className = 'winner-card';
    div.style.animationDelay = `${i * 0.15}s`;
    div.innerHTML = `<strong>${w.name}</strong><small>${w.dept || ''}</small>`;
    winnersList.appendChild(div);
  });
  winnersPanel.classList.remove('hidden');
  updateStatus('抽奖完成');
  fireConfetti();
}

function showIdle() {
  updatePool();
  roller.textContent = currentPool.length > 0 ? '准备开始' : '请添加参与人员';
  prizeTitle.textContent = '幸运大抽奖';
  prizeSubtitle.textContent = '敬请期待';
  winnersPanel.classList.add('hidden');
  updateStatus('等待开始');
}

function updateStatus(text) {
  statusText.textContent = text;
}

onSync(msg => {
  if (msg.action === 'draw') {
    const { prizeName, winners } = msg.payload;
    updatePool();
    const pool = currentPool.length > 0 ? currentPool : getData().participants;
    if (pool.length > 0) {
      prizeTitle.textContent = prizeName;
      prizeSubtitle.textContent = '正在抽取中...';
      startRolling(pool);
      setTimeout(() => stopRolling(winners, prizeName), 3500);
    }
  } else if (msg.action === 'reset') {
    showIdle();
  }
});

fullscreenBtn.addEventListener('click', () => {
  const docEl = document.documentElement;
  if (!document.fullscreenElement) {
    docEl.requestFullscreen().catch(() => {});
  } else {
    document.exitFullscreen().catch(() => {});
  }
});

showIdle();

/* Confetti */
function fireConfetti() {
  const ctx = confettiCanvas.getContext('2d');
  confettiCanvas.width = window.innerWidth;
  confettiCanvas.height = window.innerHeight;
  const particles = [];
  const colors = ['#ff0', '#f0f', '#0ff', '#0f0', '#fa0', '#f00'];
  for (let i = 0; i < 180; i++) {
    particles.push({
      x: window.innerWidth / 2,
      y: window.innerHeight / 2,
      vx: (Math.random() - 0.5) * 20,
      vy: (Math.random() - 0.5) * 20 - 5,
      color: colors[Math.floor(Math.random() * colors.length)],
      size: Math.random() * 8 + 4,
      life: 120
    });
  }

  function animate() {
    ctx.clearRect(0, 0, confettiCanvas.width, confettiCanvas.height);
    let alive = false;
    particles.forEach(p => {
      if (p.life <= 0) return;
      alive = true;
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.3;
      p.life--;
      ctx.fillStyle = p.color;
      ctx.globalAlpha = Math.max(0, p.life / 120);
      ctx.fillRect(p.x, p.y, p.size, p.size);
    });
    if (alive) requestAnimationFrame(animate);
    else ctx.clearRect(0, 0, confettiCanvas.width, confettiCanvas.height);
  }
  animate();
}

window.addEventListener('resize', () => {
  confettiCanvas.width = window.innerWidth;
  confettiCanvas.height = window.innerHeight;
});
