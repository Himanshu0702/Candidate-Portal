import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  ArrowLeft, ArrowRight, BriefcaseBusiness, Check, CircleUserRound, Eye,
  Clock3, FileText, Filter, LogOut, MapPin, Plus, Search, ShieldCheck, Sparkles, Trash2, Users, X,
} from 'lucide-react'

const API_BASE = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081').replace(/\/$/, '')
const TOKEN_KEY = 'candidate-portal-session'
const emptyFilters = { query: '', location: '', currentTitle: '', skill: '', minExperience: '', maxExperience: '' }
const emptyCandidate = {
  firstName: '', lastName: '', email: '', phone: '', location: '', currentTitle: '',
  yearsOfExperience: '', skills: '', summary: '',
}

async function api(path, { token, ...options } = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })
  if (response.status === 204) return null
  const body = await response.json().catch(() => null)
  if (!response.ok) {
    const message = body?.message || body?.detail || body?.title || `Request failed (${response.status})`
    throw new Error(message)
  }
  return body
}

function readSession() {
  try {
    const value = JSON.parse(sessionStorage.getItem(TOKEN_KEY))
    if (!value?.accessToken || (value.expiresAt && Date.parse(value.expiresAt) <= Date.now())) return null
    return value
  } catch {
    return null
  }
}

function App() {
  const [session, setSession] = useState(readSession)
  const [candidates, setCandidates] = useState([])
  const [page, setPage] = useState({ number: 0, totalPages: 0, totalElements: 0 })
  const [filters, setFilters] = useState(emptyFilters)
  const [draftFilters, setDraftFilters] = useState(emptyFilters)
  const [sortMode, setSortMode] = useState('newest')
  const [authMode, setAuthMode] = useState('login')
  const [authForm, setAuthForm] = useState({ username: '', password: '' })
  const [modal, setModal] = useState(null)
  const [form, setForm] = useState(emptyCandidate)
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const loadCandidates = useCallback(async (targetPage = 0, activeFilters = filters, currentSession = session) => {
    if (!currentSession?.accessToken) return
    setLoading(true)
    setError('')
    const params = new URLSearchParams({ page: String(targetPage), size: '10', sort: sortMode })
    Object.entries(activeFilters).forEach(([key, value]) => {
      if (value !== '') params.set(key, value)
    })
    try {
      const result = await api(`/api/candidates?${params}`, { token: currentSession.accessToken })
      setCandidates(result.content || [])
      setPage({ number: result.number || 0, totalPages: result.totalPages || 0, totalElements: result.totalElements || 0 })
    } catch (requestError) {
      if (/401|403|unauthorized|forbidden/i.test(requestError.message)) signOut()
      else setError(requestError.message)
    } finally {
      setLoading(false)
    }
  }, [filters, session, sortMode])

  useEffect(() => {
    if (session) loadCandidates(0, filters, session)
  }, [session, filters, loadCandidates])

  function signOut() {
    sessionStorage.removeItem(TOKEN_KEY)
    setSession(null)
    setCandidates([])
    setNotice('')
  }

  async function submitAuth(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const result = await api(`/api/auth/${authMode === 'login' ? 'login' : 'register'}`, {
        method: 'POST', body: JSON.stringify(authForm),
      })
      sessionStorage.setItem(TOKEN_KEY, JSON.stringify(result))
      setSession(result)
      setAuthForm({ username: '', password: '' })
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  function startCreate() {
    setForm(emptyCandidate)
    setModal({ type: 'create' })
    setError('')
  }

  function startEdit(candidate) {
    setForm({ ...candidate, skills: (candidate.skills || []).join(', '), yearsOfExperience: candidate.yearsOfExperience ?? '' })
    setModal({ type: 'edit', id: candidate.id })
    setError('')
  }

  async function viewCandidate(candidate) {
    setError('')
    setModal({ type: 'view', candidate: null, loading: true })
    try {
      const details = await api(`/api/candidates/${candidate.id}`, { token: session.accessToken })
      setModal({ type: 'view', candidate: details, loading: false })
    } catch (requestError) {
      setModal(null)
      setError(requestError.message)
    }
  }

  async function saveCandidate(event) {
    event.preventDefault()
    const editing = modal.type === 'edit'
    const skills = form.skills.split(',').map((skill) => skill.trim()).filter(Boolean)
    const payload = {
      firstName: form.firstName.trim(), lastName: form.lastName.trim(), email: form.email.trim(),
      phone: form.phone.trim(), location: editing ? form.location.trim() : form.location.trim() || null,
      currentTitle: editing ? form.currentTitle.trim() : form.currentTitle.trim() || null,
      yearsOfExperience: form.yearsOfExperience === '' ? null : Number(form.yearsOfExperience),
      skills, summary: editing ? form.summary.trim() : form.summary.trim() || null,
    }
    setSaving(true)
    setError('')
    try {
      await api(editing ? `/api/candidates/${modal.id}` : '/api/candidates', {
        method: editing ? 'PATCH' : 'POST', token: session.accessToken, body: JSON.stringify(payload),
      })
      setModal(null)
      setNotice(editing ? 'Candidate updated' : 'Candidate added')
      await loadCandidates(0, filters, session)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  async function deleteCandidate(candidate) {
    if (!window.confirm(`Delete ${candidate.firstName} ${candidate.lastName}? This cannot be undone.`)) return
    setError('')
    try {
      await api(`/api/candidates/${candidate.id}`, { method: 'DELETE', token: session.accessToken })
      setNotice('Candidate deleted')
      await loadCandidates(page.number, filters, session)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  function applyFilters(event) {
    event.preventDefault()
    const next = { ...draftFilters }
    setFilters(next)
    setPage({ number: 0, totalPages: 0, totalElements: 0 })
  }

  function clearFilters() {
    setDraftFilters(emptyFilters)
    setFilters(emptyFilters)
  }

  const greeting = useMemo(() => {
    const hour = new Date().getHours()
    return hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening'
  }, [])

  if (!session) {
    return <AuthScreen mode={authMode} setMode={(mode) => { setAuthMode(mode); setError('') }} form={authForm}
      setForm={setAuthForm} onSubmit={submitAuth} loading={saving} error={error} />
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#top" aria-label="Candidate Portal home">
          <span className="brand-mark"><Users size={19} strokeWidth={2.4} /></span>
          <span>talent<span className="brand-light">desk</span></span>
        </a>
        <div className="side-label">WORKSPACE</div>
        <button className="nav-item active"><Users size={17} /> Candidates <span className="nav-count">{page.totalElements}</span></button>
        <div className="sidebar-bottom">
          <div className="secure-card"><ShieldCheck size={17} /><div><strong>Private workspace</strong><span>Your session is secured</span></div></div>
          <button className="account-button" onClick={signOut}>
            <span className="avatar">{session.username?.slice(0, 1).toUpperCase()}</span>
            <span className="account-copy"><strong>{session.username}</strong><small>Signed in</small></span>
            <LogOut size={16} className="logout-icon" />
          </button>
        </div>
      </aside>

      <main className="main-area" id="top">
        <header className="topbar">
          <div className="breadcrumb">Workspace <span>/</span> <strong>Candidates</strong></div>
          <div className="topbar-right"><span className="online-dot" /> API connected <span className="top-divider" /> <CircleUserRound size={18} /></div>
        </header>
        <div className="page-content">
          <section className="welcome-row">
            <div><div className="eyebrow">TALENT DIRECTORY <span className="eyebrow-line" /></div>
              <h1>{greeting}, {session.username}</h1>
              <p className="subtitle">Find the right people for your next opportunity.</p></div>
            <button className="primary-button" onClick={startCreate}><Plus size={17} /> Add candidate</button>
          </section>

          {notice && <div className="notice"><Check size={16} />{notice}<button onClick={() => setNotice('')} aria-label="Dismiss"><X size={15} /></button></div>}
          {error && !modal && <div className="alert"><span>{error}</span><button onClick={() => setError('')} aria-label="Dismiss"><X size={15} /></button></div>}

          <section className="stat-grid">
            <div className="stat-card"><div className="stat-icon green"><Users size={18} /></div><div><span>Total candidates</span><strong>{page.totalElements}</strong></div><span className="stat-note">in your directory</span></div>
            <div className="stat-card"><div className="stat-icon blue"><BriefcaseBusiness size={18} /></div><div><span>Page results</span><strong>{candidates.length}</strong></div><span className="stat-note">currently displayed</span></div>
            <div className="stat-card"><div className="stat-icon amber"><Sparkles size={18} /></div><div><span>Search filters</span><strong>{Object.values(filters).filter(Boolean).length}</strong></div><span className="stat-note">active criteria</span></div>
          </section>

          <section className="filter-panel">
            <div className="panel-heading"><div className="panel-title"><span className="heading-icon"><Filter size={16} /></span><div><h2>Find candidates</h2><p>Search and narrow your talent pool</p></div></div><button className="text-button" onClick={clearFilters}>Clear filters</button></div>
            <form className="filter-form" onSubmit={applyFilters}>
              <label className="search-field"><Search size={16} /><input value={draftFilters.query} onChange={(e) => setDraftFilters({ ...draftFilters, query: e.target.value })} placeholder="Name, email, title or location" /></label>
              <label className="filter-field"><MapPin size={15} /><input value={draftFilters.location} onChange={(e) => setDraftFilters({ ...draftFilters, location: e.target.value })} placeholder="Location" /></label>
              <label className="filter-field"><BriefcaseBusiness size={15} /><input value={draftFilters.currentTitle} onChange={(e) => setDraftFilters({ ...draftFilters, currentTitle: e.target.value })} placeholder="Current title" /></label>
              <label className="filter-field"><Sparkles size={15} /><input value={draftFilters.skill} onChange={(e) => setDraftFilters({ ...draftFilters, skill: e.target.value })} placeholder="Exact skill" /></label>
              <div className="experience-filter"><span>Experience</span><input aria-label="Minimum experience" type="number" min="0" value={draftFilters.minExperience} onChange={(e) => setDraftFilters({ ...draftFilters, minExperience: e.target.value })} placeholder="Min" /><span>to</span><input aria-label="Maximum experience" type="number" min="0" value={draftFilters.maxExperience} onChange={(e) => setDraftFilters({ ...draftFilters, maxExperience: e.target.value })} placeholder="Max" /><span>yrs</span></div>
              <button className="filter-submit" type="submit">Search <ArrowRight size={15} /></button>
            </form>
          </section>

          <section className="results-panel">
            <div className="results-heading"><div><h2>Candidate directory</h2><p>{page.totalElements} {page.totalElements === 1 ? 'profile' : 'profiles'} found</p></div><div className="results-tools"><label className="sr-only" htmlFor="candidate-sort">Sort candidates</label><select id="candidate-sort" className="view-select" value={sortMode} onChange={(event) => { setSortMode(event.target.value); setPage({ number: 0, totalPages: 0, totalElements: 0 }) }}><option value="newest">Newest</option><option value="name">Last name A–Z</option><option value="updated">Recently updated</option></select></div></div>
            <div className="table-wrap"><table><thead><tr><th>Candidate</th><th>Current role</th><th>Location</th><th>Experience</th><th>Skills</th><th>Updated</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>{loading ? <tr><td colSpan="7"><div className="loading-state"><span className="spinner" />Loading candidate profiles…</div></td></tr> : candidates.length ? candidates.map((candidate, index) => <CandidateRow key={candidate.id} candidate={candidate} index={index} onView={viewCandidate} onEdit={startEdit} onDelete={deleteCandidate} />) : <tr><td colSpan="7"><div className="empty-state"><div className="empty-icon"><Users size={22} /></div><strong>No candidates found</strong><span>Try adjusting your search, or add someone to your directory.</span><button className="secondary-button" onClick={startCreate}><Plus size={15} /> Add candidate</button></div></td></tr>}</tbody>
            </table></div>
            <div className="pagination"><span>Showing <strong>{candidates.length ? page.number * 10 + 1 : 0}–{page.number * 10 + candidates.length}</strong> of <strong>{page.totalElements}</strong></span><div><button disabled={page.number <= 0 || loading} onClick={() => loadCandidates(page.number - 1)} aria-label="Previous page"><ArrowLeft size={15} /></button><span>Page {page.totalPages ? page.number + 1 : 0} of {page.totalPages}</span><button disabled={page.number + 1 >= page.totalPages || loading} onClick={() => loadCandidates(page.number + 1)} aria-label="Next page"><ArrowRight size={15} /></button></div></div>
          </section>
          <footer className="footer"><span>TalentDesk <span>·</span> Candidate management</span><span>Built for thoughtful hiring</span></footer>
        </div>
      </main>
      {modal?.type === 'view' ? <CandidateDetailsModal modal={modal} onClose={() => setModal(null)} /> : modal && <CandidateModal modal={modal} form={form} setForm={setForm} onClose={() => { setModal(null); setError('') }} onSubmit={saveCandidate} loading={saving} error={error} />}
    </div>
  )
}

function AuthScreen({ mode, setMode, form, setForm, onSubmit, loading, error }) {
  return <main className="auth-layout"><section className="auth-story"><a className="brand auth-brand" href="#"><span className="brand-mark"><Users size={19} /></span><span>talent<span className="brand-light">desk</span></span></a><div className="story-content"><span className="story-kicker"><span /> RECRUITMENT, WITH CLARITY</span><h1>Good people<br />make great<br /><em>possibilities.</em></h1><p>A calmer place to manage your talent pipeline, discover potential, and make your next great hire.</p><div className="story-stat"><div className="stacked-avatars"><span>AR</span><span>JM</span><span>SK</span><span>+</span></div><div><strong>Built for better hiring</strong><small>Your candidate workspace awaits</small></div></div></div><div className="story-footer">Candidate Portal <span>·</span> Secure recruitment workspace</div></section>
    <section className="auth-form-side"><div className="auth-box"><span className="auth-label">YOUR WORKSPACE</span><h2>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h2><p className="auth-subtitle">{mode === 'login' ? 'Sign in to continue to your candidate directory.' : 'Set up an account to start managing candidates.'}</p>
      <div className="auth-tabs"><button className={mode === 'login' ? 'selected' : ''} onClick={() => setMode('login')}>Sign in</button><button className={mode === 'register' ? 'selected' : ''} onClick={() => setMode('register')}>Create account</button></div>
      {error && <div className="alert auth-error">{error}</div>}
      <form onSubmit={onSubmit} className="auth-fields"><label>Username<input autoComplete="username" minLength="3" maxLength="50" required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} placeholder="Your username" /></label><label>Password<input autoComplete={mode === 'login' ? 'current-password' : 'new-password'} type="password" minLength={mode === 'login' ? 1 : 12} maxLength="72" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder={mode === 'login' ? 'Your password' : 'At least 12 characters'} /></label><button className="auth-submit" disabled={loading}>{loading ? 'Please wait…' : mode === 'login' ? 'Sign in to workspace' : 'Create account'} <ArrowRight size={16} /></button></form>
      <div className="auth-security"><ShieldCheck size={16} /><span>Your credentials are protected with secure authentication.</span></div></div><div className="auth-version">TalentDesk <span>·</span> Candidate Portal</div></section></main>
}

function CandidateRow({ candidate, index, onView, onEdit, onDelete }) {
  const initials = `${candidate.firstName?.[0] || ''}${candidate.lastName?.[0] || ''}`.toUpperCase()
  const colors = ['mint', 'lavender', 'peach', 'sky']
  const updated = candidate.updatedAt ? new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric', year: 'numeric' }).format(new Date(candidate.updatedAt)) : '—'
  return <tr><td><div className="person-cell"><span className={`person-avatar ${colors[index % colors.length]}`}>{initials}</span><div><strong>{candidate.firstName} {candidate.lastName}</strong><span>{candidate.email}</span></div></div></td><td><span className="role-name">{candidate.currentTitle || '—'}</span></td><td><span className="location-cell"><MapPin size={13} />{candidate.location || '—'}</span></td><td>{candidate.yearsOfExperience == null ? '—' : `${candidate.yearsOfExperience} yrs`}</td><td><div className="skill-list">{(candidate.skills || []).slice(0, 2).map((skill) => <span className="skill-chip" key={skill}>{skill}</span>)}{candidate.skills?.length > 2 && <span className="more-chip">+{candidate.skills.length - 2}</span>}{!candidate.skills?.length && <span className="muted">—</span>}</div></td><td><span className="updated-cell"><Clock3 size={13} />{updated}</span></td><td><div className="row-actions"><button onClick={() => onView(candidate)} aria-label={`View ${candidate.firstName}`} title="View"><Eye size={15} /></button><button onClick={() => onEdit(candidate)} aria-label={`Edit ${candidate.firstName}`} title="Edit"><FileText size={15} /></button><button onClick={() => onDelete(candidate)} aria-label={`Delete ${candidate.firstName}`} title="Delete"><Trash2 size={15} /></button></div></td></tr>
}

function CandidateDetailsModal({ modal, onClose }) {
  const candidate = modal.candidate
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><section className="candidate-modal details-modal" role="dialog" aria-modal="true" aria-labelledby="candidate-details-title"><header className="modal-header"><div><span className="modal-kicker">CANDIDATE PROFILE</span><h2 id="candidate-details-title">{candidate ? `${candidate.firstName} ${candidate.lastName}` : 'Loading profile'}</h2><p>{candidate?.currentTitle || 'Candidate details'}</p></div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={18} /></button></header>
    {modal.loading || !candidate ? <div className="loading-state details-loading"><span className="spinner" />Loading candidate details…</div> : <div className="details-content"><div className="details-grid"><div className="detail-item"><span>Email</span><strong>{candidate.email || '—'}</strong></div><div className="detail-item"><span>Phone</span><strong>{candidate.phone || '—'}</strong></div><div className="detail-item"><span>Location</span><strong>{candidate.location || '—'}</strong></div><div className="detail-item"><span>Experience</span><strong>{candidate.yearsOfExperience == null ? '—' : `${candidate.yearsOfExperience} years`}</strong></div></div><section className="details-section"><h3>Skills</h3><div className="detail-skills">{candidate.skills?.length ? candidate.skills.map((skill) => <span className="skill-chip" key={skill}>{skill}</span>) : <span className="muted">No skills added</span>}</div></section><section className="details-section"><h3>Professional summary</h3><p className="candidate-summary">{candidate.summary || 'No summary provided.'}</p></section><div className="details-dates"><span>Created {candidate.createdAt ? new Date(candidate.createdAt).toLocaleString() : '—'}</span><span>Updated {candidate.updatedAt ? new Date(candidate.updatedAt).toLocaleString() : '—'}</span></div><div className="modal-actions"><button className="secondary-button" onClick={onClose}>Close</button></div></div>}</section></div>
}

function CandidateModal({ modal, form, setForm, onClose, onSubmit, loading, error }) {
  const words = form.summary.trim() ? form.summary.trim().split(/\s+/).length : 0
  const field = (name, value) => setForm({ ...form, [name]: value })
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><section className="candidate-modal" role="dialog" aria-modal="true" aria-labelledby="candidate-modal-title"><header className="modal-header"><div><span className="modal-kicker">CANDIDATE PROFILE</span><h2 id="candidate-modal-title">{modal.type === 'edit' ? 'Edit candidate' : 'Add a candidate'}</h2><p>Keep their details current for your team.</p></div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={18} /></button></header>
    {error && <div className="alert modal-error">{error}</div>}
    <form onSubmit={onSubmit} className="candidate-form"><div className="form-grid"><label>First name *<input required maxLength="30" value={form.firstName} onChange={(e) => field('firstName', e.target.value)} /></label><label>Last name *<input required maxLength="30" value={form.lastName} onChange={(e) => field('lastName', e.target.value)} /></label><label>Email address *<input type="email" required maxLength="254" value={form.email} onChange={(e) => field('email', e.target.value)} /></label><label>Phone number *<input required inputMode="numeric" pattern="[0-9]{10}" maxLength="10" title="Enter exactly 10 digits" value={form.phone} onChange={(e) => field('phone', e.target.value.replace(/\D/g, '').slice(0, 10))} /></label><label>Current title<input maxLength="30" value={form.currentTitle || ''} onChange={(e) => field('currentTitle', e.target.value)} placeholder="e.g. Product Designer" /></label><label>Location<input maxLength="30" value={form.location || ''} onChange={(e) => field('location', e.target.value)} placeholder="e.g. Bengaluru" /></label><label>Years of experience {modal.type === 'edit' && <span className="label-hint">blank keeps current value</span>}<input type="number" min="0" step="1" value={form.yearsOfExperience} onChange={(e) => field('yearsOfExperience', e.target.value)} placeholder="0" /></label><label>Skills <span className="label-hint">comma separated</span><input value={form.skills} onChange={(e) => field('skills', e.target.value)} placeholder="Java, Spring Boot, PostgreSQL" /></label></div><label className="summary-field">Professional summary<textarea rows="4" value={form.summary || ''} onChange={(e) => field('summary', e.target.value)} placeholder="A concise overview of their experience and strengths…" /><span className={words > 400 ? 'word-count over' : 'word-count'}>{words} / 400 words</span></label><div className="modal-actions"><button type="button" className="secondary-button" onClick={onClose}>Cancel</button><button type="submit" disabled={loading || words > 400} className="primary-button">{loading ? 'Saving…' : <>{modal.type === 'edit' ? 'Save changes' : 'Add candidate'} <ArrowRight size={15} /></>}</button></div></form></section></div>
}

export default App
