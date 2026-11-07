// Страница входа: POST /api/v1/auth/login -> { token, type, expiresIn, roles }

// Уже залогинен — сразу на свою страницу
if (getSession()) location.href = homePage();

const form = document.getElementById('loginForm');
const errorBox = document.getElementById('error');
const infoBox = document.getElementById('info');
const submitBtn = document.getElementById('submitBtn');

if (new URLSearchParams(location.search).has('expired')) {
  infoBox.textContent = 'Сессия истекла, войди заново.';
  infoBox.hidden = false;
}

// Кнопки с тестовыми аккаунтами подставляют логин и пароль
document.querySelectorAll('.demo-list button').forEach(b => b.onclick = () => {
  form.email.value = b.dataset.email;
  form.password.value = b.dataset.pass;
});

form.addEventListener('submit', async e => {
  e.preventDefault();
  errorBox.hidden = true;
  infoBox.hidden = true;

  const email = form.email.value.trim();
  const password = form.password.value;
  if (!email || !password) return showError('Введи email и пароль');
  if (!form.email.checkValidity()) return showError('Некорректный email');

  submitBtn.disabled = true;
  submitBtn.textContent = 'Входим…';
  try {
    const auth = await api('/auth/login', { method: 'POST', body: { email, password } });
    saveSession(auth, email);
    location.href = homePage();
  } catch (err) {
    // Неверный пароль Spring отдаёт как 401/403 без понятного текста
    showError(err.status === 401 || err.status === 403 ? 'Неверный email или пароль' : err.message);
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = 'Войти';
  }
});

function showError(msg) {
  errorBox.textContent = msg;
  errorBox.hidden = false;
}