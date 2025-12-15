// Логика страницы товара

async function loadProduct() {
    const urlParams = new URLSearchParams(window.location.search);
    const productId = urlParams.get('id');

    if (!productId) {
        window.location.href = '/catalog.html';
        return;
    }

    try {
        const response = await fetch(`/api/products/${productId}`);
        const product = await response.json();

        displayProduct(product);
    } catch (error) {
        console.error('Ошибка загрузки товара:', error);
        showMessage('Товар не найден', 'error');
        setTimeout(() => {
            window.location.href = '/catalog.html';
        }, 2000);
    }
}

function displayProduct(product) {
    const container = document.getElementById('product-detail');

    // Основное изображение
    const mainImage = product.imageUrls && product.imageUrls[0]
        ? product.imageUrls[0]
        : '/images/placeholder.jpg';

    // Галерея изображений
    let galleryHtml = '';
    if (product.imageUrls && product.imageUrls.length > 0) {
        galleryHtml = product.imageUrls.map((url, index) => `
            <img src="${url}" alt="${product.name} - фото ${index + 1}"
                 onclick="changeMainImage('${url}')"
                 class="thumbnail ${index === 0 ? 'active' : ''}">
        `).join('');
    }

    // Доступные размеры
    let sizesHtml = '';
    if (product.sizes && product.sizes.length > 0) {
        sizesHtml = product.sizes
            .filter(size => size.quantity > 0)
            .map(size => `
                <label class="size-option">
                    <input type="radio" name="size" value="${size.size}"
                           ${size.quantity > 0 ? '' : 'disabled'}>
                    <span class="size-label">${size.size}</span>
                    <span class="size-stock">${size.quantity} шт.</span>
                </label>
            `).join('');
    }

    container.innerHTML = `
        <div class="product-main">
            <div class="product-gallery">
                <div class="main-image">
                    <img src="${mainImage}" alt="${product.name}" id="main-product-image">
                </div>
                <div class="image-thumbnails">
                    ${galleryHtml}
                </div>
            </div>

            <div class="product-info">
                <h1>${product.name}</h1>
                <div class="product-meta">
                    <span class="category">${product.category || 'Без категории'}</span>
                    <span class="brand">${product.brand || 'Без бренда'}</span>
                </div>

                <div class="product-price">
                    <span class="price">${formatPrice(product.price)} ₽</span>
                </div>

                <div class="product-description">
                    <h3>Описание</h3>
                    <p>${product.description || 'Описание отсутствует'}</p>
                </div>

                <div class="product-details">
                    <h3>Детали</h3>
                    <ul>
                        ${product.color ? `<li><strong>Цвет:</strong> ${product.color}</li>` : ''}
                        ${product.material ? `<li><strong>Материал:</strong> ${product.material}</li>` : ''}
                    </ul>
                </div>

                <div class="product-actions">
                    <div class="size-selector">
                        <h3>Выберите размер:</h3>
                        <div class="size-options">
                            ${sizesHtml || '<p>Нет доступных размеров</p>'}
                        </div>
                    </div>

                    <div class="quantity-selector">
                        <label>Количество:</label>
                        <div class="quantity-controls">
                            <button onclick="changeQuantity(-1)">-</button>
                            <input type="number" id="quantity" value="1" min="1" max="10">
                            <button onclick="changeQuantity(1)">+</button>
                        </div>
                    </div>

                    <button onclick="addToCart()" class="btn btn-primary btn-large">
                        <i class="fas fa-cart-plus"></i> Добавить в корзину
                    </button>
                </div>
            </div>
        </div>
    `;
}

function changeMainImage(url) {
    document.getElementById('main-product-image').src = url;

    // Обновить активный класс у миниатюр
    document.querySelectorAll('.thumbnail').forEach(thumb => {
        thumb.classList.remove('active');
        if (thumb.src.includes(url)) {
            thumb.classList.add('active');
        }
    });
}

function changeQuantity(delta) {
    const input = document.getElementById('quantity');
    let value = parseInt(input.value) || 1;
    value += delta;

    if (value < 1) value = 1;
    if (value > 10) value = 10;

    input.value = value;
}

async function addToCart() {
    const urlParams = new URLSearchParams(window.location.search);
    const productId = urlParams.get('id');

    const sizeInput = document.querySelector('input[name="size"]:checked');
    if (!sizeInput) {
        showMessage('Выберите размер', 'error');
        return;
    }

    const size = parseFloat(sizeInput.value);
    const quantity = parseInt(document.getElementById('quantity').value) || 1;

    try {
        const response = await fetch('/api/cart/add', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                productId: parseInt(productId),
                size: size,
                quantity: quantity
            })
        });

        if (response.ok) {
            showMessage('Товар добавлен в корзину', 'success');
            updateCartCount();
        } else {
            const error = await response.json();
            showMessage(error.error || 'Ошибка добавления', 'error');
        }
    } catch (error) {
        showMessage('Ошибка сети', 'error');
    }
}