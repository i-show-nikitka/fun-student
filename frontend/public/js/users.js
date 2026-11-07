// Страница пользователей, доступна только SUPER_ADMIN.

let users = [];
let editing = null;   // пользователь, которого редактируем (null = создаём нового)

if (requireRole('SUPER_ADMIN')) {
  renderHeader('users');
  init();
}

function init() {
  document.getElementById('addBtn').onclick = () => openForm(null);
  document.getElementById('userForm').onsubmit = submit;
  load();
}

// GET /users -> { responses: [{id, email, roles: ["ADMIN"]}], totalCount }
async function load() {
  try {
    const data = await api('/users');
    users = ((data && data.responses) || []).sort((a, b) => a.id - b.id);
    render();
  } catch (err) {
    document.getElementById('count').textContent = '';
    showEmpty('Не удалось загрузить: ' + err.message);
  }
}

function render() {
  const me = getSession().email;
  document.getElementById('count').textContent = `Всего: ${users.length}`;
  document.getElementById('rows').innerHTML = users.map(u => `
    <tr>
      <td class="col-id">${u.id}</td>
      <td>${esc(u.email)} ${u.email === me ? '<span class="badge badge-gray">это вы</span>' : ''}</td>
      <td>${(u.roles || []).map(r => `<span class="badge">${roleName(r)}</span>`).join('') || '—'}</td>
      <td class="col-actions">
        <button class="btn-link btn-sm" onclick="openForm(${u.id})">Роли</button>
        ${u.email === me ? '' : `<button class="btn-link btn-sm danger" onclick="remove(${u.id})">Удалить</button>`}
      </td>
    </tr>`).join('');

  if (!users.length) showEmpty('Пользователей нет');
  else document.getElementById('empty').hidden = true;
}

function showEmpty(text) {
  const el = document.getElementById('empty');
  el.textContent = text;
  el.hidden = false;
}

function openForm(id) {
  editing = id ? users.find(u => u.id === id) : null;
  const f = document.getElementById('userForm');
  f.reset();
  document.getElementById('userError').hidden = true;
  document.getElementById('userTitle').textContent = editing ? 'Роли пользователя' : 'Новый пользователь';
  document.getElementById('passField').hidden = !!editing;
  document.getElementById('editHint').hidden = !editing;
  f.email.readOnly = !!editing;
  if (editing) {
    f.email.value = editing.email;
    f.querySelectorAll('[name=roles]').forEach(c => c.checked = editing.roles.includes(c.value));
  }
  document.getElementById('userModal').showModal();
}

async function submit(e) {
  e.preventDefault();
  const f = e.target;
  const email = f.email.value.trim();
  const password = f.password.value;
  const roles = [...f.querySelectorAll('[name=roles]:checked')].map(c => c.value);

  if (!email || !f.email.checkValidity()) return formError('Введи корректный email');
  if (!editing && password.length < 4) return formError('Пароль минимум 4 символа');
  if (!roles.length) return formError('Выбери хотя бы одну роль');

  try {
    if (editing) {
      // PUT /users/{id}: бэк ищет пользователя по email из тела и меняет ему роли
      await api('/users/' + editing.id, { method: 'PUT', body: { email, roles } });
      toast('Роли обновлены');
    } else {
      // POST /users/save { email, password, roles }
      await api('/users/save', { method: 'POST', body: { email, password, roles } });
      toast('Пользователь создан');
    }
    document.getElementById('userModal').close();
    load();
  } catch (err) {
    // Если email занят, бэк кидает EmailAlreadyExistsException без обработчика, то есть просто 500
    formError(!editing && err.status === 500
      ? 'Не удалось создать. Скорее всего, такой email уже есть.'
      : err.message);
  }
}

// DELETE /users/{id}
async function remove(id) {
  const u = users.find(x => x.id === id);
  if (!await confirmDialog(`Удалить пользователя ${u.email}?`)) return;
  try {
    await api('/users/' + id, { method: 'DELETE' });
    toast('Пользователь удалён');
    load();
  } catch (err) {
    toast(err.message, 'error');
  }
}

function formError(msg) {
  const box = document.getElementById('userError');
  box.textContent = msg;
  box.hidden = false;
}