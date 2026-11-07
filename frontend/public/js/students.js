// Страница студентов.
// Смотреть могут ADMIN и TEACHER, добавлять / менять / удалять — только ADMIN.

let students = [];
const isAdmin = hasRole('ADMIN');

if (requireRole('ADMIN', 'TEACHER')) {
  renderHeader('students');
  init();
}

function init() {
  document.getElementById('addBtn').hidden = !isAdmin;
  document.getElementById('addBtn').onclick = openCreate;
  document.getElementById('search').oninput = render;
  document.getElementById('createForm').onsubmit = submitCreate;
  document.getElementById('editForm').onsubmit = submitEdit;
  load();
}

// GET /student -> { response: [{id, name, surname}], totalCount }
async function load() {
  try {
    const data = await api('/student');
    students = (data && data.response) || [];
    render();
  } catch (err) {
    document.getElementById('count').textContent = '';
    showEmpty('Не удалось загрузить список: ' + err.message);
  }
}

function render() {
  const q = document.getElementById('search').value.trim().toLowerCase();
  const list = students
    .filter(s => (s.name + ' ' + s.surname).toLowerCase().includes(q))
    .sort((a, b) => a.id - b.id);

  document.getElementById('count').textContent =
    `Всего: ${students.length}` + (q ? ` · найдено: ${list.length}` : '');

  document.getElementById('rows').innerHTML = list.map(s => `
    <tr>
      <td class="col-id">${s.id}</td>
      <td>${esc(s.name)}</td>
      <td>${esc(s.surname)}</td>
      <td class="col-actions">
        <button class="btn-link btn-sm" onclick="openView(${s.id})">Подробнее</button>
        ${isAdmin ? `
          <button class="btn-link btn-sm" onclick="openEdit(${s.id})">Изменить</button>
          <button class="btn-link btn-sm danger" onclick="remove(${s.id})">Удалить</button>` : ''}
      </td>
    </tr>`).join('');

  if (!students.length) showEmpty('Студентов пока нет');
  else if (!list.length) showEmpty('Никого не нашли');
  else document.getElementById('empty').hidden = true;
}

function showEmpty(text) {
  const el = document.getElementById('empty');
  el.textContent = text;
  el.hidden = false;
}

// ---------- Просмотр ----------

// GET /student/{id} -> { id, name, surname, phoneNumber, email }
async function openView(id) {
  try {
    const s = await api('/student/' + id);
    const val = v => v ? esc(v) : '<span class="empty-val">не указан</span>';
    document.getElementById('viewBody').innerHTML = `
      <dt>ID</dt><dd>${s.id}</dd>
      <dt>Имя</dt><dd>${esc(s.name)}</dd>
      <dt>Фамилия</dt><dd>${esc(s.surname)}</dd>
      <dt>Телефон</dt><dd>${val(s.phoneNumber)}</dd>
      <dt>Email</dt><dd>${val(s.email)}</dd>`;
    document.getElementById('viewActions').innerHTML = isAdmin
      ? `<button class="btn btn-ghost" data-close>Закрыть</button>
         <button class="btn" onclick="document.getElementById('viewModal').close(); openEdit(${s.id})">Изменить</button>`
      : `<button class="btn btn-ghost" data-close>Закрыть</button>`;
    document.getElementById('viewModal').showModal();
  } catch (err) {
    toast(err.message, 'error');
  }
}

// ---------- Добавление ----------

function openCreate() {
  const f = document.getElementById('createForm');
  f.reset();
  document.getElementById('createError').hidden = true;
  document.getElementById('createModal').showModal();
  f.name.focus();
}

// POST /student/save, тело: { name, surname, phone_number, email }
async function submitCreate(e) {
  e.preventDefault();
  const f = e.target;
  const body = {
    name: f.name.value.trim(),
    surname: f.surname.value.trim(),
    phone_number: f.phone.value.trim() || null,   // в StudentRequest поле называется phone_number
    email: f.email.value.trim() || null,
  };
  if (!body.name || !body.surname) return formError('createError', 'Имя и фамилия обязательны');
  if (!f.email.checkValidity()) return formError('createError', 'Некорректный email');

  try {
    const created = await api('/student/save', { method: 'POST', body });
    document.getElementById('createModal').close();
    toast(`Студент ${created.name} ${created.surname} добавлен`);
    load();
  } catch (err) {
    formError('createError', err.message);
  }
}

// ---------- Редактирование ----------

let editingId = null;

async function openEdit(id) {
  try {
    const s = await api('/student/' + id);
    editingId = id;
    const f = document.getElementById('editForm');
    f.name.value = s.name ?? '';
    f.surname.value = s.surname ?? '';
    f.phone.value = s.phoneNumber ?? '';
    f.email.value = s.email ?? '';
    document.getElementById('editError').hidden = true;
    document.getElementById('editModal').showModal();
    f.phone.focus();
  } catch (err) {
    toast(err.message, 'error');
  }
}

// PUT /student/{id}, тело: { phoneNumber, email } (тут уже camelCase)
async function submitEdit(e) {
  e.preventDefault();
  const f = e.target;
  if (!f.email.checkValidity()) return formError('editError', 'Некорректный email');
  try {
    await api('/student/' + editingId, {
      method: 'PUT',
      body: { phoneNumber: f.phone.value.trim(), email: f.email.value.trim() },
    });
    document.getElementById('editModal').close();
    toast('Изменения сохранены');
    load();
  } catch (err) {
    formError('editError', err.message);
  }
}

// ---------- Удаление ----------

// DELETE /student/{id}
async function remove(id) {
  const s = students.find(x => x.id === id);
  if (!await confirmDialog(`Удалить студента ${s.name} ${s.surname}?`)) return;
  try {
    await api('/student/' + id, { method: 'DELETE' });
    toast('Студент удалён');
    load();
  } catch (err) {
    toast(err.message, 'error');
  }
}

function formError(boxId, msg) {
  const box = document.getElementById(boxId);
  box.textContent = msg;
  box.hidden = false;
}