// Функции авторизации

// Обновление UI в зависимости от авторизации
async function updateAuthUI() {
    try {
        const response = await fetch('/api/auth/me');

        if (response.ok) {
            const user = await response.json();

            // Скрыть ссылки для входа
            document.querySelectorAll('#auth-links').forEach(el => {
                el.style.display = 'none';
            });

            // Показать меню пользователя
            document.querySelectorAll('#user-menu').forEach(el => {
                el.style.display = 'flex';
            });

            // Установить имя пользователя
            document.querySelectorAll('#user-name').forEach(el => {
                el.textContent = user.name;
            });

            return user;
        } else {
            // Показать ссылки для входа
            document.querySelectorAll('#auth-links').forEach(el => {
                el.style.display = 'flex';
            });

            // Скрыть меню пользователя
            document.querySelectorAll('#user-menu').forEach(el => {
                el.style.display = 'none';
            });

            return null;
        }
    } catch (error) {
        console.error('Ошибка проверки авторизации:', error);
        return null;
    }
}

// Выход
async function logout() {
    try {
        await fetch('/api/auth/logout', { method: 'POST' });
        window.location.href = '/';
    } catch (error) {
        console.error('Ошибка выхода:', error);
    }
}

// Проверка авторизации для защищенных страниц
async function checkAuth() {
    const user = await updateAuthUI();
    if (!user) {
        window.location.href = '/login.html';
        return false;
    }
    return true;
}