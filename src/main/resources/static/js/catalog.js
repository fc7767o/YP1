// Логика каталога товаров

let currentPage = 0;
const pageSize = 12;

async function loadProducts(page = 0) {
    currentPage = page;

    const category = document.getElementById('filter-category')?.value || '';
    const brand = document.getElementById('filter-brand')?.value || '';
    const minPrice = document.getElementById('min-price')?.value || '';
    const maxPrice = document.getElementById('max-price')?.value || '';
    const sortBy = document.getElementById('sort-by')?.value || 'createdAt';
    const sortDir = document.getElementById('sort-dir')?.value || 'desc';

    let url = `/api/products?page=${page}&size=${pageSize}&sortBy=${sortBy}&sortDir=${sortDir}`;

    if (category) url += `&category=${encodeURIComponent(category)}`;
    if (brand) url += `&brand=${encodeURIComponent(brand)}`;
    if (minPrice) url += `&minPrice=${minPrice}`;
    if (maxPrice) url += `&maxPrice=${maxPrice}`;

    try {
        const response = await fetch(url);
        const data = await response.json();

        displayProducts(data.content);
        updatePagination(data);
    } catch (error) {
        console.error('Ошибка загрузки товаров:', error);
        showMessage('Ошибка загрузки товаров', 'error');
    }
}

function displayProducts(products) {
    const container = document.getElementById('products-grid');

    if (!products || products.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-shoe-prints fa-3x"></i>
                <h3>Товары не найдены</h3>
                <p>Попробуйте изменить параметры фильтрации</p>
            </div>
        `;
        return;
    }

    let html = '';
    products.forEach(product => {
        const imageUrl = product.imageUrls && product.imageUrls[0]
            ? product.imageUrls[0]
            : '/images/placeholder.jpg';

        html += `
            <div class="product-card">
                <div class="product-image">
                    <img src="${imageUrl}" alt="${product.name}"
                         onerror="this.src='/images/placeholder.jpg'">
                </div>
                <div class="product-info">
                    <h3>${product.name}</h3>
                    <p class="product-category">${product.category || 'Без категории'}</p>
                    <p class="product-brand">${product.brand || 'Без бренда'}</p>
                    <div class="product-price">
                        <span class="price">${formatPrice(product.price)} ₽</span>
                    </div>
                    <div class="product-actions">
                        <a href="/product.html?id=${product.id}" class="btn btn-outline">
                            Подробнее
                        </a>
                        <button onclick="addToCartQuick(${product.id})" class="btn btn-primary">
                            <i class="fas fa-cart-plus"></i>
                        </button>
                    </div>
                </div>
            </div>
        `;
    });

    container.innerHTML = html;
}

function updatePagination(data) {
    const container = document.getElementById('pagination');

    if (data.totalPages <= 1) {
        container.innerHTML = '';
        return;
    }

    let html = '<div class="pagination-controls">';

    // Кнопка "Назад"
    if (data.number > 0) {
        html += `<button onclick="loadProducts(${data.number - 1})" class="btn btn-outline">
                    <i class="fas fa-chevron-left"></i>
                 </button>`;
    }

    // Страницы
    for (let i = 0; i < data.totalPages; i++) {
        if (i === data.number) {
            html += `<button class="btn btn-primary active">${i + 1}</button>`;
        } else {
            html += `<button onclick="loadProducts(${i})" class="btn btn-outline">${i + 1}</button>`;
        }
    }

    // Кнопка "Вперед"
    if (data.number < data.totalPages - 1) {
        html += `<button onclick="loadProducts(${data.number + 1})" class="btn btn-outline">
                    <i class="fas fa-chevron-right"></i>
                 </button>`;
    }

    html += '</div>';
    container.innerHTML = html;
}

async function loadBrands() {
    try {
        const response = await fetch('/api/products?size=100');
        const data = await response.json();

        const brands = [...new Set(data.content.map(p => p.brand).filter(b => b))];
        const select = document.getElementById('filter-brand');

        brands.forEach(brand => {
            const option = document.createElement('option');
            option.value = brand;
            option.textContent = brand;
            select.appendChild(option);
        });
    } catch (error) {
        console.error('Ошибка загрузки брендов:', error);
    }
}

async function searchProducts() {
    const query = document.getElementById('search-input').value;

    if (!query.trim()) {
        loadProducts();
        return;
    }

    try {
        const response = await fetch(`/api/products/search?q=${encodeURIComponent(query)}`);
        const products = await response.json();

        displayProducts(products);
        document.getElementById('pagination').innerHTML = '';
    } catch (error) {
        console.error('Ошибка поиска:', error);
        showMessage('Ошибка поиска товаров', 'error');
    }
}

function applyFilters() {
    loadProducts(0);
}

function resetFilters() {
    document.getElementById('filter-category').value = '';
    document.getElementById('filter-brand').value = '';
    document.getElementById('min-price').value = '';
    document.getElementById('max-price').value = '';
    loadProducts(0);
}

async function addToCartQuick(productId) {
    // Для быстрого добавления используем размер по умолчанию
    try {
        const response = await fetch('/api/cart/add', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                productId: productId,
                size: 42, // Размер по умолчанию
                quantity: 1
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