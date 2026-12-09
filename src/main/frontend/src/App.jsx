import { useCallback, useEffect, useMemo, useState } from 'react'
import { cartCount, cartSubtotal, formatPrice } from './storefrontUtils.js'
import './App.css'

const initialProducts = [
  { productId: 'demo-1', productName: 'Form ceramic table lamp', categoryName: 'Home & Living', description: 'A warm sculptural lamp for a softer evening routine.', price: 89, specialPrice: 75.65, discount: 15, quantity: 24, productImage: 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=1000&q=85' },
  { productId: 'demo-2', productName: 'Cloud cotton throw', categoryName: 'Home & Living', description: 'A breathable cotton throw woven for slow Sunday mornings.', price: 64, specialPrice: 57.6, discount: 10, quantity: 40, productImage: 'https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1000&q=85' },
  { productId: 'demo-3', productName: 'Everyday leather tote', categoryName: 'Style & Wear', description: 'A clean-lined carryall with room for daily essentials.', price: 118, specialPrice: 103.84, discount: 12, quantity: 18, productImage: 'https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=1000&q=85' },
  { productId: 'demo-4', productName: 'Weekend runner', categoryName: 'Style & Wear', description: 'Lightweight everyday trainers with an all-day fit.', price: 96, specialPrice: 88.32, discount: 8, quantity: 30, productImage: 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=1000&q=85' },
  { productId: 'demo-5', productName: 'Studio wireless headphones', categoryName: 'Everyday Tech', description: 'Balanced wireless sound in a comfortable design.', price: 149, specialPrice: 134.1, discount: 10, quantity: 16, productImage: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1000&q=85' },
  { productId: 'demo-6', productName: 'Arc portable speaker', categoryName: 'Everyday Tech', description: 'A compact speaker with rich sound for home and away.', price: 79, specialPrice: 75.05, discount: 5, quantity: 28, productImage: 'https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=1000&q=85' },
]

const savedCart = () => {
  try {
    return JSON.parse(localStorage.getItem('yourchoice.cart') || '[]')
  } catch {
    return []
  }
}

const savedSession = () => {
  try {
    return JSON.parse(localStorage.getItem('yourchoice.session') || 'null')
  } catch {
    return null
  }
}

async function api(path, options = {}, token) {
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })
  const body = response.status === 204 ? null : await response.json().catch(() => null)
  if (!response.ok) {
    const message = body?.message || Object.values(body || {}).find((value) => typeof value === 'string') || 'Something went wrong. Please try again.'
    throw new Error(message)
  }
  return body
}

function App() {
  const [products, setProducts] = useState(initialProducts)
  const [categories, setCategories] = useState([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [queryInput, setQueryInput] = useState('')
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('all')
  const [sort, setSort] = useState('featured')
  const [cart, setCart] = useState(savedCart)
  const [session, setSession] = useState(savedSession)
  const [drawer, setDrawer] = useState(false)
  const [authOpen, setAuthOpen] = useState(false)
  const [authMode, setAuthMode] = useState('login')
  const [authStep, setAuthStep] = useState('credentials')
  const [authForm, setAuthForm] = useState({ fullName: '', email: '', password: '', code: '' })
  const [developmentCode, setDevelopmentCode] = useState('')
  const [address, setAddress] = useState('')
  const [orders, setOrders] = useState([])
  const [showOrders, setShowOrders] = useState(false)
  const [loading, setLoading] = useState(false)
  const [notice, setNotice] = useState('')
  const [catalogUnavailable, setCatalogUnavailable] = useState(false)

  const loadCatalog = useCallback(async () => {
    try {
      const params = new URLSearchParams({ pageNumber: String(page), pageSize: '12', sortBy: sort === 'price-low' || sort === 'price-high' ? 'specialPrice' : 'productName', sortOrder: sort === 'price-high' ? 'DESC' : 'ASC' })
      const productsPath = query
        ? `/public/products/${encodeURIComponent(query)}?${params}`
        : category !== 'all'
          ? `/public/${category}/products?${params}`
          : `/public/products?${params}`
      const [productResponse, categoryResponse] = await Promise.all([
        api(productsPath),
        categories.length ? Promise.resolve(null) : api('/public/getcategories?pageNumber=0&pageSize=50&sortBy=categoryName&sortOrder=ASC'),
      ])
      const list = productResponse?.data || []
      setProducts(list)
      setTotalPages(Math.max(productResponse?.totalPages || 1, 1))
      setCatalogUnavailable(false)
      if (categoryResponse) setCategories(categoryResponse.response || [])
    } catch {
      setCatalogUnavailable(true)
      setProducts(initialProducts)
      setTotalPages(1)
    } finally {
      setLoading(false)
    }
  }, [category, categories.length, page, query, sort])

  useEffect(() => {
    const timer = window.setTimeout(() => { void loadCatalog() }, 0)
    return () => window.clearTimeout(timer)
  }, [loadCatalog])
  useEffect(() => { localStorage.setItem('yourchoice.cart', JSON.stringify(cart)) }, [cart])
  useEffect(() => {
    if (session) localStorage.setItem('yourchoice.session', JSON.stringify(session))
    else localStorage.removeItem('yourchoice.session')
  }, [session])
  useEffect(() => {
    if (!notice) return undefined
    const timer = window.setTimeout(() => setNotice(''), 3200)
    return () => window.clearTimeout(timer)
  }, [notice])

  const visibleProducts = useMemo(() => {
    const matches = products.filter((product) => category === 'all' || catalogUnavailable || String(product.categoryId) === String(category))
    if (sort === 'price-low') return [...matches].sort((a, b) => effectivePrice(a) - effectivePrice(b))
    if (sort === 'price-high') return [...matches].sort((a, b) => effectivePrice(b) - effectivePrice(a))
    return matches
  }, [catalogUnavailable, category, products, sort])

  function submitSearch(event) {
    event.preventDefault()
    setLoading(true)
    setPage(0)
    setQuery(queryInput.trim())
    setCategory('all')
  }

  function addToCart(product) {
    setCart((current) => {
      const existing = current.find((item) => String(item.productId) === String(product.productId))
      if (existing) return current.map((item) => String(item.productId) === String(product.productId) ? { ...item, quantity: item.quantity + 1 } : item)
      return [...current, { ...product, quantity: 1 }]
    })
    setNotice(`${product.productName} added to your bag`)
  }

  function changeQuantity(productId, amount) {
    setCart((current) => current
      .map((item) => String(item.productId) === String(productId) ? { ...item, quantity: item.quantity + amount } : item)
      .filter((item) => item.quantity > 0))
  }

  async function submitAuth(event) {
    event.preventDefault()
    try {
      if (authMode === 'register') {
        await api('/auth/register', { method: 'POST', body: JSON.stringify({ fullName: authForm.fullName, email: authForm.email, password: authForm.password }) })
        setAuthMode('login')
        setNotice('Account created. Sign in to verify your email and continue.')
        return
      }
      if (authStep === 'credentials') {
        const result = await api('/auth/login', { method: 'POST', body: JSON.stringify({ email: authForm.email, password: authForm.password }) })
        setDevelopmentCode(result?.developmentCode || '')
        setAuthStep('code')
        setNotice('Check your email or local verification code.')
        return
      }
      const result = await api('/auth/verify', { method: 'POST', body: JSON.stringify({ email: authForm.email, code: authForm.code }) })
      setSession(result)
      setAuthOpen(false)
      setAuthStep('credentials')
      setAuthForm({ fullName: '', email: '', password: '', code: '' })
      setDevelopmentCode('')
      setNotice(`Welcome, ${result.customer.fullName}`)
    } catch (error) {
      setNotice(error.message)
    }
  }

  async function loadOrders() {
    if (!session?.accessToken) {
      setAuthOpen(true)
      return
    }
    try {
      setOrders(await api('/orders', {}, session.accessToken))
      setShowOrders(true)
      setDrawer(true)
    } catch (error) {
      setNotice(error.message)
    }
  }

  async function placeOrder() {
    if (!session?.accessToken) {
      setAuthOpen(true)
      setNotice('Sign in with email verification to place your order.')
      return
    }
    if (!address.trim()) {
      setNotice('Add a delivery address to continue.')
      return
    }
    try {
      const order = await api('/orders', {
        method: 'POST',
        body: JSON.stringify({
          shippingAddress: address.trim(),
          paymentMethod: 'COD',
          items: cart.map((item) => ({ productId: Number(item.productId), quantity: item.quantity })),
        }),
      }, session.accessToken)
      setCart([])
      setAddress('')
      setShowOrders(false)
      setDrawer(false)
      setNotice(`Order #${order.orderId} placed. Payment is cash on delivery.`)
      loadCatalog()
    } catch (error) {
      setNotice(error.message)
    }
  }

  function chooseCategory(id) {
    setLoading(true)
    setCategory(String(id))
    setPage(0)
    setQuery('')
    setQueryInput('')
  }

  return (
    <div className="store-shell">
      <div className="announcement">A little something for your everyday <span>✦</span> Complimentary shipping over $100</div>
      <header className="site-header">
        <a className="wordmark" href="#top" aria-label="YourChoice home">your<span>choice</span><i>.</i></a>
        <nav className="main-nav" aria-label="Main navigation">
          <a href="#shop">Shop all</a>
          <a href="#shop" onClick={() => chooseCategory(categories[0]?.categoryId || 'all')}>Home</a>
          <a href="#shop" onClick={() => chooseCategory(categories[1]?.categoryId || 'all')}>Style</a>
          <a href="#story">Our story</a>
        </nav>
        <div className="header-actions">
          <form className="search-form" onSubmit={submitSearch} role="search">
            <span aria-hidden="true">⌕</span>
            <input aria-label="Search products" value={queryInput} onChange={(event) => setQueryInput(event.target.value)} placeholder="Search the edit" />
            {queryInput && <button type="button" aria-label="Clear search" onClick={() => { setQueryInput(''); setQuery('') }}>×</button>}
          </form>
          {session ? (
            <button className="icon-button account-button" onClick={loadOrders} aria-label="View your orders"><span className="account-initial">{session.customer.fullName.slice(0, 1).toUpperCase()}</span></button>
          ) : (
            <button className="icon-button account-button" onClick={() => { setAuthOpen(true); setAuthMode('login') }} aria-label="Sign in">♙</button>
          )}
          {session && <button className="text-button signout-button" onClick={() => { setSession(null); setNotice('You have signed out') }}>Sign out</button>}
          <button className="bag-button" onClick={() => { setShowOrders(false); setDrawer(true) }} aria-label={`Open bag, ${cartCount(cart)} items`}>
            <span>Bag</span><span className="bag-count">{cartCount(cart)}</span>
          </button>
        </div>
      </header>

      <main id="top">
        <section className="hero-banner">
          <div className="hero-copy">
            <p className="eyebrow">A considered collection · Vol. 01</p>
            <h1>Find your kind<br />of <em>everyday.</em></h1>
            <p className="hero-description">Thoughtful things for the spaces you make, the places you go, and the moments in between.</p>
            <a className="primary-button" href="#shop">Explore the collection <span>↗</span></a>
            <div className="hero-note"><span className="note-line" /> Made for living, chosen by you</div>
          </div>
          <div className="hero-art" role="img" aria-label="Warm, curated home interior">
            <div className="hero-image hero-image-main" />
            <div className="hero-image hero-image-detail" />
            <div className="hero-sticker"><span>GOOD<br />THINGS</span><b>✳</b></div>
            <div className="hero-index">YC — 001 / 2026</div>
          </div>
          <div className="hero-bottom"><span>01 — 06</span><div className="hero-progress"><i /></div><span>SCROLL TO DISCOVER ↓</span></div>
        </section>

        <section className="trust-strip" aria-label="Store benefits">
          <span>✳ Curated with care</span><span>◇ Quality that lasts</span><span>↗ Easy 30-day returns</span><span>♡ Independent by nature</span>
        </section>

        <section className="shop-section" id="shop">
          <div className="section-heading">
            <div><p className="eyebrow">The good stuff</p><h2>Shop the collection<span>.</span></h2></div>
            <p className="section-aside">Useful, beautiful, and always<br />a little unexpected.</p>
          </div>
          <div className="shop-toolbar">
            <div className="category-tabs" aria-label="Filter by category">
              <button className={category === 'all' ? 'active' : ''} onClick={() => chooseCategory('all')}>Everything</button>
              {categories.map((item) => <button key={item.categoryId} className={String(item.categoryId) === category ? 'active' : ''} onClick={() => chooseCategory(item.categoryId)}>{item.categoryName}</button>)}
            </div>
            <label className="sort-control">Sort <select value={sort} onChange={(event) => { setLoading(true); setSort(event.target.value); setPage(0) }} aria-label="Sort products">
              <option value="featured">Featured</option><option value="price-low">Price: low to high</option><option value="price-high">Price: high to low</option>
            </select></label>
          </div>
          {catalogUnavailable && <div className="backend-note"><span>Preview mode</span> The API is offline. Showing the sample collection; start the Spring Boot app to enable live products and checkout.</div>}
          {query && <div className="results-line">Showing results for <strong>“{query}”</strong><button onClick={() => { setQuery(''); setQueryInput('') }}>Clear</button></div>}
          <div className="product-grid" aria-live="polite">
            {visibleProducts.map((product, index) => <ProductCard key={product.productId} product={product} index={index} onAdd={() => addToCart(product)} />)}
          </div>
          {!loading && visibleProducts.length === 0 && <div className="empty-state"><span>✳</span><h3>No pieces found just yet.</h3><p>Try another search or explore the full collection.</p><button className="text-button" onClick={() => { setQuery(''); setQueryInput(''); chooseCategory('all') }}>See everything →</button></div>}
          {loading && <div className="loading-line"><span /> Finding your favorites…</div>}
          {!catalogUnavailable && totalPages > 1 && <div className="pagination"><button disabled={page === 0} onClick={() => { setLoading(true); setPage((value) => Math.max(0, value - 1)) }}>← Previous</button><span>Page {page + 1} of {totalPages}</span><button disabled={page + 1 >= totalPages} onClick={() => { setLoading(true); setPage((value) => value + 1) }}>Next →</button></div>}
        </section>

        <section className="editorial" id="story">
          <div className="editorial-photo"><span>THE EVERYDAY EDIT — 01</span></div>
          <div className="editorial-copy"><p className="eyebrow">A note from us</p><h2>Less, but<br /><em>more meaningful.</em></h2><p>We look for pieces that earn their place. Honest materials, thoughtful details, and a point of view that feels like yours.</p><a href="#shop" className="underlined-link">Get to know the edit <span>↗</span></a><span className="editorial-seal">Y<br />C</span></div>
        </section>
      </main>

      <footer className="site-footer"><a className="wordmark" href="#top">your<span>choice</span><i>.</i></a><p>Good things for the life you live.</p><div><a href="#shop">Shop</a><a href="#story">Our story</a><a href="mailto:hello@yourchoice.local">Contact</a></div><small>© 2026 YourChoice Studio. Made for everyday living.</small></footer>

      {drawer && <div className="overlay" onMouseDown={(event) => { if (event.target === event.currentTarget) setDrawer(false) }}>
        <aside className="side-drawer" aria-label={showOrders ? 'Your orders' : 'Your shopping bag'}>
          <div className="drawer-heading"><div><p className="eyebrow">YourChoice</p><h2>{showOrders ? 'Your orders' : `Your bag (${cartCount(cart)})`}</h2></div><button className="close-button" onClick={() => setDrawer(false)} aria-label="Close panel">×</button></div>
          {showOrders ? <OrderList orders={orders} /> : <>
            {cart.length === 0 ? <div className="drawer-empty"><span>♡</span><h3>Your bag is taking a breather.</h3><p>Find something that feels like you.</p><button className="primary-button" onClick={() => setDrawer(false)}>Continue browsing</button></div> : <>
              <div className="cart-lines">{cart.map((item) => <CartLine key={item.productId} item={item} onChange={changeQuantity} />)}</div>
              <div className="checkout-box"><label htmlFor="shipping-address">Delivery address</label><textarea id="shipping-address" rows="3" value={address} onChange={(event) => setAddress(event.target.value)} placeholder="Street, city, postal code" />
                <div className="checkout-method"><span>Payment</span><strong>Cash on delivery <small>Demo checkout</small></strong></div>
                <div className="checkout-total"><span>Subtotal</span><strong>{formatPrice(cartSubtotal(cart))}</strong></div>
                <button className="primary-button checkout-button" onClick={placeOrder}>{session ? 'Place your order' : 'Sign in to checkout'} <span>↗</span></button>
                <p className="checkout-note">Shipping and any applicable taxes are confirmed at checkout.</p>
              </div>
            </>}
          </>}
        </aside>
      </div>}

      {authOpen && <div className="overlay modal-overlay" onMouseDown={(event) => { if (event.target === event.currentTarget) setAuthOpen(false) }}>
        <section className="auth-modal" role="dialog" aria-modal="true" aria-labelledby="auth-title">
          <button className="close-button modal-close" onClick={() => { setAuthOpen(false); setAuthStep('credentials') }} aria-label="Close sign in">×</button>
          <p className="eyebrow">Your little corner of good things</p>
          <h2 id="auth-title">{authStep === 'code' ? 'One last little step.' : authMode === 'register' ? 'Make yourself at home.' : 'Welcome back.'}</h2>
          <p className="auth-subtitle">{authStep === 'code' ? `Enter the 6-digit code sent to ${authForm.email}.` : authMode === 'register' ? 'Create an account to keep your orders in one place.' : 'Sign in to check out and see your orders.'}</p>
          <form onSubmit={submitAuth} className="auth-form">
            {authMode === 'register' && authStep === 'credentials' && <label>Your name<input autoComplete="name" required value={authForm.fullName} onChange={(event) => setAuthForm({ ...authForm, fullName: event.target.value })} /></label>}
            {authStep !== 'code' ? <>
              <label>Email address<input type="email" autoComplete="email" required value={authForm.email} onChange={(event) => setAuthForm({ ...authForm, email: event.target.value })} /></label>
              <label>Password<input type="password" autoComplete={authMode === 'register' ? 'new-password' : 'current-password'} minLength="8" required value={authForm.password} onChange={(event) => setAuthForm({ ...authForm, password: event.target.value })} /></label>
            </> : <label>Verification code<input autoFocus inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength="6" required value={authForm.code} onChange={(event) => setAuthForm({ ...authForm, code: event.target.value.replace(/\D/g, '') })} /></label>}
            {developmentCode && authStep === 'code' && <div className="dev-code">Local verification code <strong>{developmentCode}</strong></div>}
            <button className="primary-button auth-submit" type="submit">{authStep === 'code' ? 'Verify and continue' : authMode === 'register' ? 'Create account' : 'Continue with email'} <span>↗</span></button>
          </form>
          <div className="auth-switch">{authStep === 'code' ? <button onClick={() => { setAuthStep('credentials'); setAuthForm({ ...authForm, code: '' }); setDevelopmentCode('') }}>← Back to sign in</button> : <>{authMode === 'login' ? 'New around here?' : 'Already have an account?'} <button onClick={() => { setAuthMode(authMode === 'login' ? 'register' : 'login'); setAuthStep('credentials') }}>{authMode === 'login' ? 'Create an account' : 'Sign in'}</button></>}</div>
          <p className="privacy-note">Your details stay yours. We only use them to make your shopping experience better.</p>
        </section>
      </div>}

      {notice && <div className="toast" role="status">{notice}<button onClick={() => setNotice('')} aria-label="Dismiss message">×</button></div>}
    </div>
  )
}

function ProductCard({ product, index, onAdd }) {
  const image = product.productImage || product.image || initialProducts[index % initialProducts.length].productImage
  const price = effectivePrice(product)
  return <article className="product-card">
    <div className="product-photo">
      <img src={image} alt={product.productName} loading="lazy" onError={(event) => { event.currentTarget.src = initialProducts[index % initialProducts.length].productImage }} />
      {product.discount > 0 && <span className="product-badge">-{Math.round(product.discount)}%</span>}
      <button className="quick-add" onClick={onAdd} aria-label={`Add ${product.productName} to bag`}>＋</button>
    </div>
    <div className="product-meta"><span>{product.categoryName || 'The edit'}</span><span>{product.quantity > 0 ? 'In stock' : 'Sold out'}</span></div>
    <h3>{product.productName}</h3>
    <p>{product.description}</p>
    <div className="product-price"><strong>{formatPrice(price)}</strong>{product.discount > 0 && <del>{formatPrice(product.price)}</del>}</div>
  </article>
}

function CartLine({ item, onChange }) {
  const image = item.productImage || item.image || initialProducts[0].productImage
  return <article className="cart-line">
    <img src={image} alt="" />
    <div className="cart-line-info"><strong>{item.productName}</strong><span>{formatPrice(effectivePrice(item))}</span><div className="quantity-control"><button onClick={() => onChange(item.productId, -1)} aria-label={`Remove one ${item.productName}`}>−</button><span>{item.quantity}</span><button onClick={() => onChange(item.productId, 1)} aria-label={`Add one ${item.productName}`}>＋</button></div></div>
    <strong className="line-total">{formatPrice(effectivePrice(item) * item.quantity)}</strong>
  </article>
}

function OrderList({ orders }) {
  if (!orders.length) return <div className="drawer-empty"><span>✳</span><h3>No orders yet.</h3><p>Your next favorite thing is waiting.</p></div>
  return <div className="order-list">{orders.map((order) => <article className="order-card" key={order.orderId}><div className="order-card-head"><strong>Order #{order.orderId}</strong><span>{order.status}</span></div><small>{new Date(order.createdAt).toLocaleDateString()}</small>{order.items.map((item) => <div className="order-item" key={`${order.orderId}-${item.productId}`}><span>{item.quantity} × {item.productName}</span><span>{formatPrice(item.unitPrice * item.quantity)}</span></div>)}<div className="order-card-total"><span>Delivery: {order.shippingAddress}</span><strong>{formatPrice(order.total)}</strong></div></article>)}</div>
}

function effectivePrice(product) {
  return Number(product.specialPrice ?? product.price ?? 0)
}

export default App
