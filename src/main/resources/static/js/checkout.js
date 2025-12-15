// Логика оформления заказа

async function loadOrderSummary() {
    try {
        const response = await fetch('/api/cart');

        if (!response.ok) {
            throw new Error('Ошибка загрузки корзины');
        }

        const cartData = await response.json();
        displayOrderSummary(cartData);
    } catch (error) {
        console.error('Ошибка:', error);
        showMessage('Ошибка загрузки данных', 'error');
        setTimeout(() => {
            window.location.href = '/cart.html';
        }, 2000);
    }
}

function displayOrderSummary(cartData) {
    const container = document.getElementById('order-items');
    let total = 0;

    if (!cartData.items || cartData.items.length === 0) {
        window.location.href = '/cart.html';
        return;
    }

    let html = '';
    cartData.items.forEach(item => {
        total += item.totalPrice;

        html += `
            <div class="order-item">
                <span>${item.productName} (${item.size}) × ${item.quantity}</span>
                <span>${formatPrice(item.totalPrice)} ₽</span>
            </div>
        `;
    });

    container.innerHTML = html;
    document.getElementById('order-total').textContent = formatPrice(total) + ' ₽';
}

async function checkAuth() {
    const user = await updateAuthUI();
    if (!user) {
        showMessage('Для оформления заказа необходимо войти в систему', 'error');
        setTimeout(() => {
            window.location.href = '/login.html';
        }, 2000);
        return false;
    }
    return true;
}

// Обработка формы заказа
document.getElementById('checkout-form').addEventListener('submit', async (e) => {
    e.preventDefault();

    if (!await checkAuth()) {
        return;
    }

    const shippingAddress = document.getElementById('shipping-address').value;
    const paymentMethod = document.getElementById('payment-method').value;

    if (!shippingAddress.trim()) {
        showMessage('Введите адрес доставки', 'error');
        return;
    }

    if (!paymentMethod) {
        showMessage('Выберите способ оплаты', 'error');
        return;
    }

    try {
        const response = await fetch('/api/orders', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                shippingAddress: shippingAddress,
                paymentMethod: paymentMethod
            })
        });

        if (response.ok) {
            const order = await response.json();
            showMessage('Заказ успешно оформлен!', 'success');

            // Перенаправление на страницу заказа
            setTimeout(() => {
                window.location.href = `/profile.html`;
            }, 2000);
        } else {
            const error = await response.json();
            showMessage(error.error || 'Ошибка оформления заказа', 'error');
        }
    } catch (error) {
        showMessage('Ошибка сети', 'error');
    }
});