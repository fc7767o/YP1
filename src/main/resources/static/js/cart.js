// Логика корзины

async function loadCart() {
    try {
        const response = await fetch('/api/cart');

        if (!response.ok) {
            throw new Error('Ошибка загрузки корзины');
        }

        const cartData = await response.json();
        displayCart(cartData);
    } catch (error) {
        console.error('Ошибка:', error);
        showMessage('Ошибка загрузки корзины', 'error');
    }
}

function displayCart(cartData) {
    const container = document.getElementById('cart-container');
    const summary = document.getElementById('cart-summary');
    const emptyCart = document.getElementById('empty-cart');

    if (!cartData.items || cartData.items.length === 0) {
        container.innerHTML = '';
        container.appendChild(emptyCart);
        emptyCart.style.display = 'block';
        summary.style.display = 'none';
        return;
    }

    emptyCart.style.display = 'none';
    summary.style.display = 'block';

    let html = '<div class="cart-items">';
    let totalItems = 0;
    let totalPrice = 0;

    cartData.items.forEach(item => {
        totalItems += item.quantity;
        totalPrice += item.totalPrice;

        html += `
            <div class="cart-item" data-id="${item.id}">
                <div class="item-image">
                    <img src="${item.imageUrl || '/images/placeholder.jpg'}"
                         alt="${item.productName}">
                </div>
                <div class="item-info">
                    <h3>${item.productName}</h3>
                    <p>Размер: ${item.size}</p>
                    <p class="item-price">${formatPrice(item.price)} ₽</p>
                </div>
                <div class="item-quantity">
                    <button onclick="updateQuantity(${item.id}, ${item.quantity - 1})">-</button>
                    <span>${item.quantity}</span>
                    <button onclick="updateQuantity(${item.id}, ${item.quantity + 1})">+</button>
                </div>
                <div class="item-total">
                    <span>${formatPrice(item.totalPrice)} ₽</span>
                </div>
                <div class="item-actions">
                    <button onclick="removeItem(${item.id})" class="btn btn-danger btn-sm">
                        <i class="fas fa-trash"></i>
                    </button>
                </div>
            </div>
        `;
    });

    html += '</div>';
    container.innerHTML = html;

    // Обновить итоги
    document.getElementById('total-items').textContent = totalItems;
    document.getElementById('total-price').textContent = formatPrice(totalPrice) + ' ₽';

    // Обновить счетчик в навигации
    updateCartCount();
}

async function updateQuantity(itemId, newQuantity) {
    if (newQuantity < 1) {
        removeItem(itemId);
        return;
    }

    try {
        const response = await fetch(`/api/cart/${itemId}?quantity=${newQuantity}`, {
            method: 'PUT'
        });

        if (response.ok) {
            loadCart();
        } else {
            const error = await response.json();
            showMessage(error.error || 'Ошибка обновления', 'error');
        }
    } catch (error) {
        showMessage('Ошибка сети', 'error');
    }
}

async function removeItem(itemId) {
    if (!confirm('Удалить товар из корзины?')) {
        return;
    }

    try {
        const response = await fetch(`/api/cart/${itemId}`, {
            method: 'DELETE'
        });

        if (response.ok) {
            showMessage('Товар удален', 'success');
            loadCart();
        }
    } catch (error) {
        showMessage('Ошибка удаления', 'error');
    }
}

async function clearCart() {
    if (!confirm('Очистить всю корзину?')) {
        return;
    }

    try {
        const response = await fetch('/api/cart', {
            method: 'DELETE'
        });

        if (response.ok) {
            showMessage('Корзина очищена', 'success');
            loadCart();
        }
    } catch (error) {
        showMessage('Ошибка очистки', 'error');
    }
}