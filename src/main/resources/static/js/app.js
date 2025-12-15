// Общие утилиты для приложения

// Показать сообщение
function showMessage(text, type = 'info') {
    const messageDiv = document.createElement('div');
    messageDiv.className = `global-message ${type}`;
    messageDiv.textContent = text;

    document.body.appendChild(messageDiv);

    setTimeout(() => {
        messageDiv.remove();
    }, 3000);
}

// Форматирование цены
function formatPrice(price) {
    return new Intl.NumberFormat('ru-RU', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }).format(price);
}

// Проверка email
function isValidEmail(email) {
    const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return re.test(email);
}

// Загрузка состояния корзины
async function updateCartCount() {
    try {
        const response = await fetch('/api/cart');
        if (response.ok) {
            const cartData = await response.json();
            const count = cartData.items.reduce((sum, item) => sum + item.quantity, 0);

            const cartCountElements = document.querySelectorAll('#cart-count');
            cartCountElements.forEach(el => {
                el.textContent = count;
            });
        }
    } catch (error) {
        // Игнорируем ошибки для неавторизованных пользователей
    }
}

// Навигация
function navigateTo(url) {
    window.location.href = url;
}