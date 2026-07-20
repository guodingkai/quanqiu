const drawPrizeSelect = document.getElementById('draw-prize');
const drawCountInput = document.getElementById('draw-count');
const excludeWinnersCheckbox = document.getElementById('exclude-winners');
const startDrawBtn = document.getElementById('start-draw-btn');
const prizeNameInput = document.getElementById('prize-name');
const prizeTotalInput = document.getElementById('prize-total');
const addPrizeBtn = document.getElementById('add-prize-btn');
const prizesTbody = document.getElementById('prizes-tbody');
const participantNameInput = document.getElementById('participant-name');
const participantDeptInput = document.getElementById('participant-dept');
const addParticipantBtn = document.getElementById('add-participant-btn');
const batchNamesInput = document.getElementById('batch-names');
const batchAddBtn = document.getElementById('batch-add-btn');
const participantsTbody = document.getElementById('participants-tbody');
const historyTbody = document.getElementById('history-tbody');
const exportBtn = document.getElementById('export-btn');
const importFileInput = document.getElementById('import-file');
const resetBtn = document.getElementById('reset-btn');

function renderPrizes() {
  const data = getData();
  prizesTbody.innerHTML = '';
  drawPrizeSelect.innerHTML = '';

  data.prizes.forEach(p => {
    const remaining = p.total - p.drawn;
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td>${p.name}</td>
      <td>${remaining} / ${p.total}</td>
      <td><button class="btn btn-small btn-danger" data-id="${p.id}">删除</button></td>
    `;
    prizesTbody.appendChild(tr);

    const opt = document.createElement('option');
    opt.value = p.id;
    opt.textContent = `${p.name}（剩余 ${remaining} / ${p.total}）`;
    drawPrizeSelect.appendChild(opt);
  });
}

function renderParticipants() {
  const data = getData();
  participantsTbody.innerHTML = '';
  data.participants.forEach(p => {
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td>${p.name}</td>
      <td>${p.dept || '-'}</td>
      <td>${p.won ? '<span class="tag tag-won">已中奖</span>' : '<span class="tag tag-pending">未中奖</span>'}</td>
      <td><button class="btn btn-small btn-danger" data-id="${p.id}">删除</button></td>
    `;
    participantsTbody.appendChild(tr);
  });
}

function renderHistory() {
  const data = getData();
  historyTbody.innerHTML = '';
  data.history.forEach(h => {
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td>${h.time}</td>
      <td>${h.prizeName}</td>
      <td>${h.winnerName}${h.winnerDept ? `（${h.winnerDept}）` : ''}</td>
    `;
    historyTbody.appendChild(tr);
  });
}

function renderAll() {
  renderPrizes();
  renderParticipants();
  renderHistory();
}

addPrizeBtn.addEventListener('click', () => {
  const name = prizeNameInput.value.trim();
  const total = parseInt(prizeTotalInput.value) || 1;
  if (!name) return alert('请输入奖项名称');
  addPrize(name, total);
  prizeNameInput.value = '';
  prizeTotalInput.value = '1';
  renderAll();
});

prizesTbody.addEventListener('click', e => {
  if (e.target.tagName === 'BUTTON') {
    removePrize(e.target.dataset.id);
    renderAll();
  }
});

addParticipantBtn.addEventListener('click', () => {
  const name = participantNameInput.value.trim();
  const dept = participantDeptInput.value.trim();
  if (!name) return alert('请输入姓名');
  addParticipant(name, dept);
  participantNameInput.value = '';
  participantDeptInput.value = '';
  renderAll();
});

batchAddBtn.addEventListener('click', () => {
  const text = batchNamesInput.value.trim();
  if (!text) return;
  const lines = text.split(/\n/);
  const list = lines.map(line => {
    const parts = line.split(/[,，]/);
    return { name: parts[0], dept: parts[1] || '' };
  }).filter(item => item.name.trim());
  if (list.length === 0) return alert('没有解析到有效姓名');
  addParticipants(list);
  batchNamesInput.value = '';
  renderAll();
  alert(`成功导入 ${list.length} 人`);
});

participantsTbody.addEventListener('click', e => {
  if (e.target.tagName === 'BUTTON') {
    removeParticipant(e.target.dataset.id);
    renderAll();
  }
});

startDrawBtn.addEventListener('click', () => {
  const prizeId = drawPrizeSelect.value;
  const count = parseInt(drawCountInput.value) || 1;
  const excludeWinners = excludeWinnersCheckbox.checked;
  if (!prizeId) return alert('请先添加奖项');

  const pool = getEligibleParticipants(excludeWinners);
  if (pool.length === 0) return alert('没有可抽奖的参与人员');

  const result = drawWinners(prizeId, count, excludeWinners);
  if (!result.success) return alert(result.message);

  broadcastSync('draw', {
    prizeId: result.prize.id,
    prizeName: result.prize.name,
    winners: result.winners
  });

  renderAll();
});

exportBtn.addEventListener('click', exportData);

importFileInput.addEventListener('change', e => {
  const file = e.target.files[0];
  if (!file) return;
  importData(file, (err, data) => {
    if (err) return alert('导入失败：文件格式错误');
    renderAll();
    alert('导入成功');
    importFileInput.value = '';
  });
});

resetBtn.addEventListener('click', () => {
  if (!confirm('确定要清空所有数据吗？此操作不可恢复。')) return;
  resetAll();
  broadcastSync('reset');
  renderAll();
});

renderAll();
