const STORAGE_KEY = 'lottery_app_data_v1';
const SYNC_KEY = 'lottery_app_sync_v1';

function generateId() {
  return Date.now().toString(36) + Math.random().toString(36).slice(2, 8);
}

function getData() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return { participants: [], prizes: [], history: [] };
    return JSON.parse(raw);
  } catch (e) {
    return { participants: [], prizes: [], history: [] };
  }
}

function saveData(data) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
}

function addParticipant(name, dept = '') {
  const data = getData();
  data.participants.push({ id: generateId(), name: name.trim(), dept: dept.trim(), won: false });
  saveData(data);
  return data;
}

function addParticipants(list) {
  const data = getData();
  list.forEach(item => {
    const name = (item.name || '').trim();
    const dept = (item.dept || '').trim();
    if (name) {
      data.participants.push({ id: generateId(), name, dept, won: false });
    }
  });
  saveData(data);
  return data;
}

function removeParticipant(id) {
  const data = getData();
  data.participants = data.participants.filter(p => p.id !== id);
  saveData(data);
  return data;
}

function clearParticipants() {
  const data = getData();
  data.participants = [];
  saveData(data);
  return data;
}

function addPrize(name, total) {
  const data = getData();
  data.prizes.push({ id: generateId(), name: name.trim(), total: Math.max(1, parseInt(total) || 1), drawn: 0 });
  saveData(data);
  return data;
}

function removePrize(id) {
  const data = getData();
  data.prizes = data.prizes.filter(p => p.id !== id);
  saveData(data);
  return data;
}

function clearPrizes() {
  const data = getData();
  data.prizes = [];
  saveData(data);
  return data;
}

function clearHistory() {
  const data = getData();
  data.history = [];
  saveData(data);
  return data;
}

function resetAll() {
  saveData({ participants: [], prizes: [], history: [] });
  return getData();
}

function getEligibleParticipants(excludeWinners = true) {
  const data = getData();
  return excludeWinners ? data.participants.filter(p => !p.won) : data.participants;
}

function drawWinners(prizeId, count, excludeWinners = true) {
  const data = getData();
  const prize = data.prizes.find(p => p.id === prizeId);
  if (!prize) return { success: false, message: '奖项不存在' };

  const remaining = prize.total - prize.drawn;
  if (remaining <= 0) return { success: false, message: '该奖项已抽完' };

  const drawCount = Math.min(count, remaining);
  const pool = excludeWinners ? data.participants.filter(p => !p.won) : [...data.participants];
  if (pool.length === 0) return { success: false, message: '没有可抽奖的参与人员' };
  if (pool.length < drawCount) return { success: false, message: `可抽奖人数不足，仅剩 ${pool.length} 人` };

  const shuffled = pool.sort(() => Math.random() - 0.5);
  const winners = shuffled.slice(0, drawCount);

  const now = new Date().toLocaleString('zh-CN');
  winners.forEach(w => {
    const p = data.participants.find(x => x.id === w.id);
    if (p) p.won = true;
    data.history.unshift({
      time: now,
      prizeId: prize.id,
      prizeName: prize.name,
      winnerId: w.id,
      winnerName: w.name,
      winnerDept: w.dept
    });
  });

  prize.drawn += drawCount;
  saveData(data);
  return { success: true, prize, winners };
}

function exportData() {
  const data = getData();
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `lottery-data-${new Date().toISOString().slice(0, 10)}.json`;
  a.click();
  URL.revokeObjectURL(url);
}

function importData(file, callback) {
  const reader = new FileReader();
  reader.onload = e => {
    try {
      const data = JSON.parse(e.target.result);
      if (!Array.isArray(data.participants) || !Array.isArray(data.prizes) || !Array.isArray(data.history)) {
        throw new Error('格式错误');
      }
      saveData(data);
      callback(null, data);
    } catch (err) {
      callback(err);
    }
  };
  reader.readAsText(file);
}

function broadcastSync(action, payload = {}) {
  localStorage.setItem(SYNC_KEY, JSON.stringify({ action, payload, time: Date.now() }));
}

function onSync(callback) {
  window.addEventListener('storage', e => {
    if (e.key === SYNC_KEY) {
      try {
        const msg = JSON.parse(e.newValue);
        callback(msg);
      } catch (err) {}
    }
  });
}
