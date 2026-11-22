import { useEffect, useMemo, useState } from 'react';
import { authApi, clearSession, readSession, saveSession } from './api/auth';
import { inventoryApi, normalizeProducts } from './api/inventory';
import { pickValue, predictionApi } from './api/prediction';

const NAV = [
  { id: 'overview', label: 'Overview', icon: '◫' },
  { id: 'inventory', label: 'Inventory', icon: '▦' },
  { id: 'movements', label: 'Stock movements', icon: '⇄' },
  { id: 'forecast', label: 'Demand forecast', icon: '⌁' },
  { id: 'users', label: 'Access & roles', icon: '♙', admin: true }
];

function Brand({ compact = false }) {
  return <div className={`brand ${compact ? 'brand-compact' : ''}`}><div className="brand-mark">S</div>{!compact && <div><div className="brand-name">stockflow<span>.</span></div><div className="brand-subtitle">INVENTORY INTELLIGENCE</div></div>}</div>;
}

function RolePill({ role }) {
  return <span className={`role-pill role-${String(role || 'user').toLowerCase()}`}>{role || 'USER'}</span>;
}

function Login({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault(); setError(''); setBusy(true);
    try {
      if (mode === 'register') {
        await authApi.register(name.trim(), email.trim(), password);
        setMode('login');
        setPassword('');
        setError('');
        window.setTimeout(() => alert('Account created. You can now sign in.'), 0);
      } else {
        const response = await authApi.login(email.trim(), password);
        saveSession(response);
        onLogin(readSession());
      }
    } catch (err) { setError(err.message || 'Unable to complete the request.'); }
    finally { setBusy(false); }
  }

  return <div className="login-shell">
    <div className="login-aside">
      <Brand />
      <div className="login-aside-copy">
        <div className="eyebrow light">INVENTORY, WITH FORESIGHT</div>
        <h1>Know what you have.<br /><span>Plan what comes next.</span></h1>
        <p>One workspace to keep products moving, inventory visible, and demand in view.</p>
        <div className="login-visual">
          <div className="visual-top"><span>INVENTORY PULSE</span><span className="live-dot">● LIVE</span></div>
          <div className="visual-bars"><i style={{ height: '34%' }} /><i style={{ height: '51%' }} /><i style={{ height: '43%' }} /><i style={{ height: '67%' }} /><i style={{ height: '59%' }} /><i style={{ height: '82%' }} /><i style={{ height: '72%' }} /><i style={{ height: '94%' }} /><i style={{ height: '79%' }} /></div>
          <div className="visual-bottom"><span>Stock movement</span><strong>+18.6%</strong></div>
        </div>
      </div>
      <div className="aside-foot">SMARTER STOCK DECISIONS · STOCKFLOW</div>
    </div>
    <div className="login-main">
      <div className="login-mobile-brand"><Brand /></div>
      <div className="login-card">
        <div className="eyebrow">WELCOME TO STOCKFLOW</div>
        <h2>{mode === 'login' ? 'Sign in to your workspace' : 'Create your account'}</h2>
        <p className="muted">{mode === 'login' ? 'Enter your details to continue.' : 'Create an account to access your workspace.'}</p>
        <form onSubmit={submit} className="form-stack">
          {mode === 'register' && <label>Full name<input value={name} onChange={e => setName(e.target.value)} placeholder="Your name" required autoComplete="name" /></label>}
          <label>Email address<input type="email" value={email} onChange={e => setEmail(e.target.value)} placeholder="you@company.com" required autoComplete="username" /></label>
          <label>Password<input type="password" value={password} onChange={e => setPassword(e.target.value)} placeholder="Enter your password" required autoComplete={mode === 'login' ? 'current-password' : 'new-password'} /></label>
          {error && <div className="alert alert-error">{error}</div>}
          <button className="button button-primary button-wide" disabled={busy}>{busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'} <span>→</span></button>
        </form>
        <div className="switch-mode">{mode === 'login' ? 'New to StockFlow?' : 'Already have an account?'} <button onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); }}>{mode === 'login' ? 'Create account' : 'Sign in'}</button></div>
        <div className="login-security"><span>▣</span> Secure sign-in powered by StockFlow Identity</div>
      </div>
      <div className="login-copyright">© {new Date().getFullYear()} StockFlow · Inventory intelligence</div>
    </div>
  </div>;
}

function MetricCard({ label, value, hint, icon, tone = 'blue' }) {
  return <div className="metric-card"><div className="metric-head"><span>{label}</span><span className={`metric-icon ${tone}`}>{icon}</span></div><div className="metric-value">{value}</div><div className="metric-hint">{hint}</div></div>;
}

function EmptyState({ icon = '▦', title, description, action }) {
  return <div className="empty-state"><div className="empty-icon">{icon}</div><h3>{title}</h3><p>{description}</p>{action}</div>;
}

function Overview({ user, token, setPage, serviceHealth, refreshHealth, forecastCount }) {
  const role = (user.role || '').toUpperCase();
  const [metrics, setMetrics] = useState({ inventory: '—', lowStock: '—', movements: '—' });
  const [metricsBusy, setMetricsBusy] = useState(true);

  async function loadMetrics() {
    setMetricsBusy(true);
    try {
      const products = normalizeProducts(await inventoryApi.listProducts(token));
      const lowStock = products.filter(product => {
        const raw = product.raw || {};
        const lowStockFlag = product.lowStock ?? raw.lowStock;
        if (typeof lowStockFlag === 'boolean') return lowStockFlag;
        const quantity = Number(product.quantity ?? product.quantityOnHand ?? raw.quantityOnHand ?? raw.quantity);
        const reorderLevel = Number(product.reorderLevel ?? raw.reorderLevel);
        return Number.isFinite(quantity) && Number.isFinite(reorderLevel) && quantity <= reorderLevel;
      }).length;

      const movementCounts = await Promise.all(products.map(async product => {
        try {
          const data = await inventoryApi.listMovements(token, product.id);
          const rows = Array.isArray(data)
            ? data
            : data?.content || data?.items || data?.movements || data?.data || [];
          return Array.isArray(rows) ? rows.length : 0;
        } catch {
          return 0;
        }
      }));

      setMetrics({
        inventory: products.length,
        lowStock,
        movements: movementCounts.reduce((total, count) => total + count, 0)
      });
    } catch {
      setMetrics({ inventory: '—', lowStock: '—', movements: '—' });
    } finally {
      setMetricsBusy(false);
    }
  }

  useEffect(() => { loadMetrics(); }, [token]);

  async function refreshDashboard() {
    await Promise.all([refreshHealth(), loadMetrics()]);
  }

  return <>
    <div className="page-heading"><div><div className="eyebrow">WORKSPACE OVERVIEW</div><h1>Good to see you, {user.name?.split(' ')[0] || 'there'}.</h1><p className="muted">Here's your StockFlow workspace at a glance.</p></div><button className="button button-soft" onClick={refreshDashboard} disabled={metricsBusy}>↻ Refresh status</button></div>
    <div className="metrics-grid">
      <MetricCard label="Inventory records" value={metricsBusy ? '…' : metrics.inventory} hint="Products in your inventory" icon="▦" tone="blue" />
      <MetricCard label="Low-stock products" value={metricsBusy ? '…' : metrics.lowStock} hint="Products at or below reorder level" icon="⚑" tone="amber" />
      <MetricCard label="Stock movements" value={metricsBusy ? '…' : metrics.movements} hint="Incoming and outgoing stock" icon="⇄" tone="green" />
      <MetricCard label="Forecasts generated" value={forecastCount} hint="Successful runs this session" icon="⌁" tone="violet" />
    </div>
    <div className="content-grid overview-grid">
      <section className="panel welcome-panel"><div className="panel-kicker">YOUR WORKSPACE</div><h2>Inventory decisions,<br />made clearer.</h2><p>Manage products, follow stock movement, and explore demand forecasts from one place.</p><div className="welcome-actions"><button className="button button-primary" onClick={() => setPage('inventory')}>Explore inventory <span>→</span></button><button className="button button-outline" onClick={() => setPage('forecast')}>View forecasts</button></div><div className="welcome-orbit orbit-one" /><div className="welcome-orbit orbit-two" /></section>
      <section className="panel service-panel"><div className="panel-title-row"><div><div className="eyebrow">SYSTEM STATUS</div><h3>Service connections</h3></div><span className="status-tag">LOCAL</span></div>
        <ServiceRow name="Authentication" detail="Port 8081 · JWT identity" status={serviceHealth.auth} />
        <ServiceRow name="Inventory" detail="Port 8082 · Products & movements" status={serviceHealth.inventory} />
        <ServiceRow name="Prediction" detail="Port 8083 · Demand forecast" status={serviceHealth.prediction} />
        <p className="service-note">Live health checks for Authentication, Inventory and Prediction services.</p>
      </section>
    </div>
    <div className="panel quick-panel"><div><div className="eyebrow">QUICK ACCESS</div><h3>Go straight to your work</h3></div><div className="quick-links"><button onClick={() => setPage('inventory')}><span className="quick-icon blue">▦</span><span><strong>Products</strong><small>Browse inventory</small></span><b>→</b></button><button onClick={() => setPage('movements')}><span className="quick-icon green">⇄</span><span><strong>Stock movements</strong><small>Track IN / OUT activity</small></span><b>→</b></button><button onClick={() => setPage('forecast')}><span className="quick-icon violet">⌁</span><span><strong>Demand forecast</strong><small>Plan future stock</small></span><b>→</b></button></div></div>
    <div className="role-note">Signed in as <strong>{user.email}</strong> <RolePill role={role} />. Your backend role controls access to protected actions.</div>
  </>;
}

function ServiceRow({ name, detail, status }) {
  const text = status === 'up' ? 'Connected' : status === 'down' ? 'Unavailable' : 'Not checked';
  return <div className="service-row"><span className={`service-indicator ${status}`} /><div className="service-copy"><strong>{name}</strong><small>{detail}</small></div><span className={`service-state ${status}`}>{text}</span></div>;
}

function Inventory({ token }) {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [loaded, setLoaded] = useState(false);

  async function load() {
    setLoading(true); setError('');
    try { setProducts(normalizeProducts(await inventoryApi.listProducts(token))); setLoaded(true); }
    catch (err) { setError(err.message); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); }, []);

  return <>
    <div className="page-heading"><div><div className="eyebrow">INVENTORY MANAGEMENT</div><h1>Products</h1><p className="muted">A clear view of the products in your inventory.</p></div><button className="button button-primary" onClick={load} disabled={loading}>↻ {loading ? 'Loading…' : 'Refresh products'}</button></div>
    {error ? <div className="panel"><div className="alert alert-warning">{error}</div><p className="muted small-text">The inventory endpoint has deliberately not been guessed. Confirm the exact product-list path with Claude's API audit, then set <code>VITE_INVENTORY_PRODUCTS_PATH</code> in `.env.local`.</p></div> : products.length === 0 ? <div className="panel"><EmptyState icon="▦" title={loaded ? 'No products found' : 'Connect your inventory'} description={loaded ? 'The API responded, but there are no product records to display.' : 'Product data will appear here when the confirmed Inventory API endpoint is configured.'} /></div> : <div className="panel table-panel"><div className="table-toolbar"><div><h3>Product catalogue</h3><p className="muted small-text">{products.length} records returned by Inventory Service</p></div><span className="status-tag">LIVE DATA</span></div><div className="table-wrap"><table><thead><tr><th>Product</th><th>SKU / ID</th><th>Category</th><th>Available stock</th><th>Reorder level</th></tr></thead><tbody>{products.map(p => <tr key={p.id}><td><strong>{p.name}</strong></td><td>{p.sku}</td><td>{p.category}</td><td>{p.quantity ?? '—'}</td><td>{p.reorderLevel ?? '—'}</td></tr>)}</tbody></table></div></div>}
  </>;
}


function Movements({ token, role }) {
  const [productId, setProductId] = useState('');
  const [rows, setRows] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);
  const [saving, setSaving] = useState(false);
  const [type, setType] = useState('IN');
  const [quantity, setQuantity] = useState('');
  const [reason, setReason] = useState('');

  const canRecord = ['ADMIN', 'MANAGER'].includes(
    String(role || '').replace('ROLE_', '').toUpperCase()
  );

  async function refreshHistory() {
    const data = await inventoryApi.listMovements(token, productId.trim());
    const list = Array.isArray(data)
      ? data
      : data?.content || data?.items || data?.movements || data?.data || [];
    setRows(Array.isArray(list) ? list : []);
  }

  async function load(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setBusy(true);

    try {
      await refreshHistory();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function recordMovement(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    const amount = Number(quantity);

    if (!productId.trim() || !Number.isInteger(amount) || amount <= 0) {
      setError('Enter a valid product ID and a positive whole-number quantity.');
      return;
    }

    setSaving(true);

    try {
      await inventoryApi.recordMovement(token, productId.trim(), {
        type,
        quantity: amount,
        reason: reason.trim()
      });

      setSuccess(`${type} movement recorded successfully.`);
      setQuantity('');
      setReason('');

      await refreshHistory();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  return <>
    <div className="page-heading">
      <div>
        <div className="eyebrow">INVENTORY ACTIVITY</div>
        <h1>Stock movements</h1>
        <p className="muted">Review incoming and outgoing stock history by product.</p>
      </div>
    </div>

    <div className="panel">
      <form className="inline-form" onSubmit={load}>
        <label>
          Product ID
          <input
            value={productId}
            onChange={e => setProductId(e.target.value)}
            placeholder="Enter a product ID"
            required
          />
        </label>
        <button className="button button-primary" disabled={busy}>
          {busy ? 'Loading…' : 'Load history'}
        </button>
      </form>

      {canRecord && (
        <form className="inline-form top-gap" onSubmit={recordMovement}>
          <label>
            Movement type
            <select value={type} onChange={e => setType(e.target.value)}>
              <option value="IN">Stock IN</option>
              <option value="OUT">Stock OUT</option>
            </select>
          </label>

          <label>
            Quantity
            <input
              type="number"
              min="1"
              step="1"
              value={quantity}
              onChange={e => setQuantity(e.target.value)}
              placeholder="Enter quantity"
              required
            />
          </label>

          <label>
            Reason
            <input
              value={reason}
              onChange={e => setReason(e.target.value)}
              placeholder="e.g. New shipment or customer order"
            />
          </label>

          <button className="button button-primary" disabled={saving}>
            {saving ? 'Recording…' : 'Record movement'}
          </button>
        </form>
      )}

      {success && <div className="alert alert-success top-gap">{success}</div>}
      {error && <div className="alert alert-warning top-gap">{error}</div>}

      {rows.length > 0 && (
        <div className="table-wrap top-gap">
          <table>
            <thead>
              <tr>
                <th>Movement</th>
                <th>Quantity</th>
                <th>Timestamp</th>
                <th>Reference</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r, i) => (
                <tr key={r.id ?? i}>
                  <td>{r.type ?? r.movementType ?? r.direction ?? '—'}</td>
                  <td>{r.quantity ?? r.amount ?? '—'}</td>
                  <td>{r.createdAt ?? r.timestamp ?? r.movedAt ?? '—'}</td>
                  <td>{r.reference ?? r.id ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {!error && rows.length === 0 && (
        <EmptyState
          icon="⇄"
          title="Movement history"
          description="Enter a product ID to retrieve its IN / OUT movement history."
        />
      )}
    </div>
  </>;
}


function Forecast({ token, onForecastGenerated }) {
  const [productId, setProductId] = useState('');
  const [forecast, setForecast] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function run(e) {
    e.preventDefault(); setBusy(true); setError(''); setForecast(null);
    try { const result = await predictionApi.forecast(token, productId.trim()); setForecast(result); onForecastGenerated?.(); }
    catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }
  const cards = forecast ? [
    ['Predicted demand', pickValue(forecast, ['predictedDemand', 'forecastDemand', 'predictedQuantity', 'demandForecast'])],
    ['Days until stockout', pickValue(forecast, ['daysUntilStockout', 'estimatedDaysUntilStockout', 'stockoutInDays'])],
    ['Reorder point', pickValue(forecast, ['reorderPoint', 'recommendedReorderPoint'])],
    ['Suggested reorder', pickValue(forecast, ['suggestedReorderQuantity', 'recommendedOrderQuantity', 'reorderQuantity'])]
  ] : [];
  return <>
    <div className="page-heading"><div><div className="eyebrow">DEMAND INTELLIGENCE</div><h1>Stock forecast</h1><p className="muted">Estimate future demand and plan replenishment before stock runs low.</p></div><span className="forecast-chip">FORECAST ENGINE</span></div>
    <div className="forecast-layout"><section className="panel forecast-form-panel"><div className="forecast-art"><div className="forecast-art-line line-a" /><div className="forecast-art-line line-b" /><div className="forecast-art-line line-c" /><div className="forecast-art-label">DEMAND OUTLOOK</div><div className="forecast-art-bars"><i /><i /><i /><i /><i /><i /><i /></div></div><h3>Generate a product forecast</h3><p className="muted">Enter a product ID. The Prediction Service will calculate demand and replenishment indicators using inventory movement history.</p><form onSubmit={run} className="form-stack"><label>Product ID<input value={productId} onChange={e => setProductId(e.target.value)} placeholder="e.g. 101" required /></label><button className="button button-primary button-wide" disabled={busy}>{busy ? 'Calculating…' : 'Generate forecast'} <span>→</span></button></form>{error && <div className="alert alert-error top-gap">{error}</div>}</section>
      <section className="panel forecast-result-panel"><div className="eyebrow">FORECAST RESULTS</div>{!forecast ? <EmptyState icon="⌁" title="Your forecast will appear here" description="Run a forecast for a product to see predicted demand, stockout timing and reorder guidance." /> : <><div className="result-heading"><div><h3>Product forecast</h3><p className="muted small-text">Product ID: {productId}</p></div><span className="status-tag">GENERATED</span></div><div className="forecast-metrics">{cards.map(([label, value]) => <div className="forecast-metric" key={label}><span>{label}</span><strong>{value === undefined ? '—' : String(value)}</strong></div>)}</div><div className="raw-result"><div className="panel-kicker">RAW API RESPONSE</div><pre>{JSON.stringify(forecast, null, 2)}</pre></div></>}</section></div>
  </>;
}

function Users({ token }) {
  const [id, setId] = useState('');
  const [role, setRole] = useState('VIEWER');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function update(e) {
    e.preventDefault(); setBusy(true); setError(''); setMessage('');
    try {
      const data = await (await import('./api/http')).request('/auth-api', `/api/auth/users/${encodeURIComponent(id)}/role`, { token, method: 'PUT', body: { role } });
      setMessage(`Role updated for ${data?.email || `user ${id}`}.`);
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }
  return <>
    <div className="page-heading"><div><div className="eyebrow">ADMINISTRATION</div><h1>Access & roles</h1><p className="muted">Update user roles. The Auth Service remains the source of truth.</p></div><RolePill role="ADMIN ONLY" /></div>
    <div className="panel narrow-panel"><h3>Update a user's role</h3><p className="muted small-text">This uses the confirmed Auth API route: PUT `/api/auth/users/{'{id}'}/role`.</p><form onSubmit={update} className="form-stack"><label>User ID<input value={id} onChange={e => setId(e.target.value)} placeholder="Enter user ID" required /></label><label>New role<select value={role} onChange={e => setRole(e.target.value)}><option>VIEWER</option><option>MANAGER</option><option>ADMIN</option></select></label><button className="button button-primary" disabled={busy}>{busy ? 'Updating…' : 'Update role'}</button></form>{message && <div className="alert alert-success top-gap">{message}</div>}{error && <div className="alert alert-error top-gap">{error}</div>}</div>
  </>;
}

export default function App() {
  const [session, setSession] = useState(() => readSession());
  const [page, setPage] = useState('overview');
  const [health, setHealth] = useState({
    auth: 'unknown',
    inventory: 'unknown',
    prediction: 'unknown'
  });
  const [healthBusy, setHealthBusy] = useState(false);
  const [forecastCount, setForecastCount] = useState(0);
  const user = session?.user;
  const role = (user?.role || '').toUpperCase();
  const title = useMemo(() => NAV.find(n => n.id === page)?.label || 'Overview', [page]);

  useEffect(() => {
    let active = true;
    async function verify() {
      if (!session?.token) return;
      try {
        const current = await authApi.me(session.token);
        if (active) setSession(prev => prev ? { ...prev, user: current } : prev);
      } catch (err) {
        if (active && err.status === 401) { clearSession(); setSession(null); }
      }
    }
    verify();
    return () => { active = false; };
  }, []);

  async function refreshHealth() {
    setHealthBusy(true);

    async function checkService(url) {
      try {
        const response = await fetch(url);

        if (!response.ok) return 'down';

        const result = await response.json();

        return result?.status === 'UP' ? 'up' : 'down';
      } catch {
        return 'down';
      }
    }

    try {
      const [auth, inventory, prediction] = await Promise.all([
        authApi.health()
          .then(result => result?.status === 'UP' ? 'up' : 'down')
          .catch(() => 'down'),

        checkService('/inventory-api/actuator/health'),

        checkService('/prediction-api/actuator/health')
      ]);

      setHealth({ auth, inventory, prediction });
    } finally {
      setHealthBusy(false);
    }
  }

  useEffect(() => { if (session?.token) refreshHealth(); }, [session?.token]);

  function logout() { clearSession(); setSession(null); setPage('overview'); }

  if (!session?.token || !user) return <Login onLogin={setSession} />;

  const visibleNav = NAV.filter(item => !item.admin || role === 'ADMIN');
  return <div className="app-shell">
    <aside className="sidebar"><div className="sidebar-brand"><Brand /></div><div className="workspace-switch"><div className="workspace-avatar">SF</div><div><strong>StockFlow Workspace</strong><small>Local environment</small></div><span>⌄</span></div><div className="nav-label">WORKSPACE</div><nav className="side-nav">{visibleNav.map(item => <button key={item.id} className={page === item.id ? 'nav-item active' : 'nav-item'} onClick={() => setPage(item.id)}><span className="nav-icon">{item.icon}</span>{item.label}{item.id === 'users' && <span className="nav-admin">ADMIN</span>}</button>)}</nav><div className="sidebar-bottom"><div className="sidebar-help"><span className="help-icon">?</span><div><strong>Need a hand?</strong><small>StockFlow workspace</small></div></div><div className="sidebar-user"><div className="user-avatar">{(user.name || user.email || 'U').slice(0, 1).toUpperCase()}</div><div className="user-info"><strong>{user.name || 'StockFlow user'}</strong><small>{user.email}</small></div><button className="more-button" title="Sign out" onClick={logout}>↗</button></div></div></aside>
    <main className="main-area"><header className="topbar"><div className="breadcrumb">StockFlow <span>/</span> <strong>{title}</strong></div><div className="topbar-right"><span className="topbar-status"><i /> Workspace active</span><button className="icon-button" title="Sign out" onClick={logout}>↗</button><div className="top-avatar">{(user.name || 'U').slice(0, 1).toUpperCase()}</div></div></header><div className="page-content">{page === 'overview' && <Overview user={user} token={session.token} setPage={setPage} serviceHealth={health} refreshHealth={refreshHealth} forecastCount={forecastCount} />}{page === 'inventory' && <Inventory token={session.token} />}{page === 'movements' && <Movements token={session.token} role={role} />}{page === 'forecast' && <Forecast token={session.token} onForecastGenerated={() => setForecastCount(count => count + 1)} />}{page === 'users' && role === 'ADMIN' && <Users token={session.token} />}{page === 'users' && role !== 'ADMIN' && <div className="alert alert-error">You do not have permission to view this page.</div>}</div><footer className="app-footer"><span>STOCKFLOW · INVENTORY INTELLIGENCE</span><span>Signed in as <strong>{user.email}</strong> · <RolePill role={role} /></span></footer></main>
  </div>;
}
