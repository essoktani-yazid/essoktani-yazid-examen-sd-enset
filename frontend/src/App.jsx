import { useCallback, useEffect, useRef, useState } from 'react';
import {
  Activity, ArrowDownLeft, ArrowDownUp, ArrowRight, ArrowUpRight, Bot, Check, ChevronRight,
  CircleAlert, Clock3, CreditCard, Landmark, LayoutGrid, Plus, RefreshCw, Send, Users, X,
} from 'lucide-react';
import {
  api, awaitProjection, demoSourceRib, formatAmount, formatDate, personTypes, statuses,
  summarize, transferTypes,
} from './bank.js';

const navigation = [
  { id: 'accueil', label: 'Vue d’ensemble', icon: LayoutGrid },
  { id: 'beneficiaires', label: 'Bénéficiaires', icon: Users },
  { id: 'virements', label: 'Virements', icon: ArrowDownUp },
  { id: 'assistant', label: 'Assistant', icon: Bot },
];

const personName = person => `${person.firstName} ${person.lastName}`;
const pendingActions = Object.entries(statuses).filter(([key]) => key !== 'PENDING');

function currentPage() {
  const slug = location.hash.slice(1);
  return navigation.some(item => item.id === slug) ? slug : 'accueil';
}

export function App() {
  const [page, setPage] = useState(currentPage);
  const [data, setData] = useState({ beneficiaries: [], transfers: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [editor, setEditor] = useState(null);

  const refresh = useCallback(async (signal) => {
    setError('');
    try {
      const [beneficiaries, transfers] = await Promise.all([
        api('/beneficiaries', { signal }), api('/transfers', { signal }),
      ]);
      if (!signal?.aborted) setData({ beneficiaries, transfers });
    } catch (cause) {
      if (!signal?.aborted) setError(cause.message);
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    const onHashChange = () => setPage(currentPage());
    window.addEventListener('hashchange', onHashChange);
    refresh(controller.signal);
    return () => {
      controller.abort();
      window.removeEventListener('hashchange', onHashChange);
    };
  }, [refresh]);

  const metadata = navigation.find(item => item.id === page);
  const beneficiaryNames = new Map(data.beneficiaries.map(item => [item.id, personName(item)]));
  const totals = summarize(data.beneficiaries, data.transfers);

  async function handleSaved(path, message, predicate) {
    setEditor(null);
    try {
      const item = await awaitProjection(path, predicate);
      setNotice(item ? message : 'Commande acceptée. La mise à jour est en cours.');
    } catch {
      setNotice('Commande acceptée. Actualisez la liste pour consulter le résultat.');
    }
    await refresh();
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <a className="brand" href="#accueil" aria-label="Rivage Banque, accueil">
          <span className="brand-mark"><Landmark size={22} /></span>
          <span>Rivage <strong>Banque</strong></span>
        </a>
        <nav aria-label="Navigation principale">
          {navigation.map(({ id, label, icon: Icon }) => (
            <a href={`#${id}`} key={id} aria-current={page === id ? 'page' : undefined}>
              <Icon size={19} /><span>{label}</span><ChevronRight className="nav-arrow" size={15} />
            </a>
          ))}
        </nav>
        <div className="sidebar-footer"><span className="demo-dot" /> Espace de démonstration</div>
      </aside>

      <div className="workspace">
        <header className="topbar">
          <span>Espace bancaire <ChevronRight size={13} /> <strong>{metadata.label}</strong></span>
          <span className="currency" title="Dirham marocain"><CreditCard size={16} /> MAD</span>
        </header>
        <main id="main">
          {error && <div className="alert" role="alert">
            <CircleAlert size={18} /><span>{error}</span>
            <button type="button" onClick={() => refresh()}><RefreshCw size={16} /> Réessayer</button>
          </div>}
          {notice && <div className="notice" role="status">
            <Check size={18} /><span>{notice}</span>
            <button type="button" aria-label="Fermer la notification" onClick={() => setNotice('')}><X size={17} /></button>
          </div>}

          {page === 'accueil' && <>
            <section className="hero">
              <div>
                <h1>Vue d’ensemble</h1>
                <p>Suivez vos virements et retrouvez vos bénéficiaires.</p>
                {data.beneficiaries.length
                  ? <button className="button hero-button" onClick={() => setEditor({ kind: 'transfer' })}>
                      <Plus size={18} /> Nouveau virement
                    </button>
                  : <button className="button hero-button" onClick={() => setEditor({ kind: 'beneficiary' })}>
                      <Plus size={18} /> Ajouter un bénéficiaire
                    </button>}
              </div>
              <div className="hero-pattern" aria-hidden="true" />
            </section>
            <div className="metrics">
              <Metric icon={Users} label="Bénéficiaires" value={totals.beneficiaries} loading={loading} />
              <Metric icon={Clock3} label="Virements en attente" value={totals.pending} tone="amber" loading={loading} />
              <Metric icon={Activity} label="Montant exécuté" value={formatAmount(totals.executedAmount)} tone="blue" loading={loading} />
            </div>
            <section className="surface">
              <div className="surface-head">
                <h2>Derniers virements</h2><a className="text-link" href="#virements">Tous les virements <ArrowRight size={16} /></a>
              </div>
              <TransferTable rows={data.transfers.slice(0, 5)} names={beneficiaryNames} loading={loading} />
            </section>
          </>}

          {page === 'beneficiaires' && <>
            <PageHeading title="Bénéficiaires" description="Consultez les destinataires enregistrés pour vos virements.">
              <button className="button primary" onClick={() => setEditor({ kind: 'beneficiary' })}><Plus size={18} /> Ajouter un bénéficiaire</button>
            </PageHeading>
            <section className="surface" aria-label="Liste des bénéficiaires">
              {loading || !data.beneficiaries.length
                ? <Empty icon={Users} label={loading ? 'Chargement des bénéficiaires…' : 'Aucun bénéficiaire enregistré'} />
                : <div className="table-scroll" role="region" aria-label="Tableau défilant" tabIndex={0}><table>
                    <thead><tr><th scope="col">Bénéficiaire</th><th scope="col">RIB</th><th scope="col">Type de personne</th></tr></thead>
                    <tbody>{data.beneficiaries.map(person => <tr key={person.id}>
                      <td><span className="table-person">
                        <span className="initials" aria-hidden="true">{person.firstName[0]}{person.lastName[0]}</span>
                        <strong>{personName(person)}</strong>
                      </span></td>
                      <td className="mono">{person.rib.replace(/(.{4})(?=.)/g, '$1 ')}</td>
                      <td><span className="person-type">{personTypes[person.personType]}</span></td>
                    </tr>)}</tbody>
                  </table></div>}
            </section>
          </>}

          {page === 'virements' && <>
            <PageHeading title="Virements" description="Consultez vos opérations et traitez les virements en attente.">
              <button className="button primary" disabled={!data.beneficiaries.length} onClick={() => setEditor({ kind: 'transfer' })}>
                <Plus size={18} /> Nouveau virement
              </button>
            </PageHeading>
            {!loading && !data.beneficiaries.length && <p className="helper">Pour créer un virement, <a href="#beneficiaires">ajoutez un bénéficiaire</a>.</p>}
            <section className="surface" aria-label="Liste des virements">
              <TransferTable rows={data.transfers} names={beneficiaryNames} loading={loading}
                onStatus={item => setEditor({ kind: 'status', item })} />
            </section>
          </>}

          <div hidden={page !== 'assistant'}><Assistant /></div>
        </main>
      </div>

      {editor && <BankDialog editor={editor} beneficiaries={data.beneficiaries}
        onClose={() => setEditor(null)} onSaved={handleSaved} />}
    </div>
  );
}

function PageHeading({ title, description, children }) {
  return <div className="page-heading">
    <div><h1>{title}</h1><p>{description}</p></div>{children}
  </div>;
}

function Metric({ icon: Icon, label, value, tone = 'teal', loading }) {
  return <div className="metric surface">
    <div className={`metric-icon ${tone}`}><Icon size={20} /></div>
    <span>{label}</span>
    <strong>{loading ? '…' : value}</strong>
  </div>;
}

function Empty({ icon: Icon, label }) {
  return <div className="empty"><Icon size={26} /> <p>{label}</p></div>;
}

function TransferTable({ rows, names, loading, onStatus }) {
  if (loading || !rows.length) {
    return <Empty icon={ArrowDownUp} label={loading ? 'Chargement des virements…' : 'Aucun virement enregistré'} />;
  }
  return <div className="table-scroll" role="region" aria-label="Tableau défilant" tabIndex={0}><table>
    <thead><tr>
      <th scope="col">Opération</th><th scope="col">Date</th><th scope="col">Type</th>
      <th scope="col">Montant</th><th scope="col">État</th>{onStatus && <th scope="col">Action</th>}
    </tr></thead>
    <tbody>{rows.map(item => <tr key={item.id}>
      <td><span className="table-person">
        <span className="operation-mark" aria-hidden="true"><ArrowUpRight size={18} /></span>
        <span><strong>{names.get(item.beneficiaryId) || 'Bénéficiaire'}</strong><small>{item.description}</small></span>
      </span></td>
      <td className="mono">{formatDate(item.date)}</td>
      <td>{transferTypes[item.type]}</td>
      <td className="mono money">{formatAmount(item.amount)}</td>
      <td><span className={`status ${item.status.toLowerCase()}`}>{statuses[item.status]}</span></td>
      {onStatus && <td>{item.status === 'PENDING'
        ? <button type="button" className="button small" onClick={() => onStatus(item)} aria-label={`Traiter le virement ${item.description}`}>Traiter</button>
        : <span role="img" aria-label="État final">—</span>}</td>}
    </tr>)}</tbody>
  </table></div>;
}

function BankDialog({ editor, beneficiaries, onClose, onSaved }) {
  const dialog = useRef(null);
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState('');
  const titles = { beneficiary: 'Ajouter un bénéficiaire', transfer: 'Nouveau virement', status: 'Traiter le virement' };

  useEffect(() => {
    const element = dialog.current;
    const trigger = document.activeElement;
    element.showModal();
    element.querySelector("[data-initial-focus]")?.focus();
    return () => {
      element.close();
      if (trigger instanceof HTMLElement && trigger.isConnected) trigger.focus();
    };
  }, []);

  async function submit(event) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setFailure('');
    const payload = Object.fromEntries(new FormData(event.currentTarget));
    try {
      if (editor.kind === 'beneficiary') {
        const receipt = await api('/beneficiaries', { method: 'POST', body: payload });
        onSaved(`/beneficiaries/${receipt.id}`, 'Bénéficiaire enregistré.');
      } else if (editor.kind === 'transfer') {
        const receipt = await api('/transfers', { method: 'POST', body: payload });
        onSaved(`/transfers/${receipt.id}`, 'Virement créé et placé en attente.');
      } else {
        const path = `/transfers/${editor.item.id}`;
        await api(`${path}/status`, { method: 'PATCH', body: payload });
        onSaved(path, `Nouvel état du virement : ${statuses[payload.status]}.`, item => item?.status === payload.status);
      }
    } catch (cause) {
      setFailure(cause.message);
      setBusy(false);
    }
  }

  return <dialog ref={dialog} aria-labelledby="dialog-title" onCancel={event => {
    event.preventDefault();
    if (!busy) onClose();
  }}>
    <header className="dialog-heading"><h2 id="dialog-title">{titles[editor.kind]}</h2>
      <button type="button" className="icon-button" aria-label="Fermer" onClick={onClose} disabled={busy}><X size={20} /></button>
    </header>
    <form onSubmit={submit}>
      {editor.kind === 'beneficiary' && <>
        <div className="form-grid">
          <label>Prénom<input name="firstName" required maxLength={80} data-initial-focus /></label>
          <label>Nom<input name="lastName" required maxLength={80} /></label>
        </div>
        <label>RIB<input name="rib" inputMode="numeric" maxLength={24} required aria-describedby="rib-hint" /></label>
        <p className="hint" id="rib-hint">Saisissez les 24 chiffres du RIB.</p>
        <label>Type de personne<select name="personType">
          {Object.entries(personTypes).map(([id, name]) => <option key={id} value={id}>{name}</option>)}
        </select></label>
      </>}
      {editor.kind === 'transfer' && <>
        <label>Bénéficiaire<select name="beneficiaryId" required defaultValue="" data-initial-focus>
          <option value="" disabled>Sélectionner un bénéficiaire</option>
          {beneficiaries.map(item => <option key={item.id} value={item.id}>{personName(item)}</option>)}
        </select></label>
        <label>RIB du compte débité<input name="sourceRib" inputMode="numeric" maxLength={24} defaultValue={demoSourceRib}
          aria-describedby="source-hint" required /></label>
        <p className="hint" id="source-hint">Compte de démonstration · solde simulé de 5 000 DH.</p>
        <div className="form-grid">
          <label>Montant (DH)<input name="amount" type="number" inputMode="decimal" min="0.01" step="0.01" required /></label>
          <label>Type<select name="type">{Object.entries(transferTypes).map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></label>
        </div>
        <label>Description<input name="description" required maxLength={240} /></label>
      </>}
      {editor.kind === 'status' && <>
        <p className="status-context">{editor.item.description} · {formatAmount(editor.item.amount)}</p>
        <label>Nouvel état<select name="status" required defaultValue="" data-initial-focus>
          <option value="" disabled>Sélectionner un état</option>
          {pendingActions.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
        </select></label>
        <p className="hint">Le nouvel état sera définitif.</p>
      </>}
      {failure && <div className="alert" role="alert"><CircleAlert size={18} /><span>{failure}</span></div>}
      <footer className="dialog-actions">
        <button type="button" className="button secondary" onClick={onClose} disabled={busy}>Fermer</button>
        <button type="submit" className="button primary" disabled={busy}>{busy ? 'Envoi…' : 'Confirmer'}</button>
      </footer>
    </form>
  </dialog>;
}

const prompts = ['Liste mes bénéficiaires', 'Quels sont les virements en attente ?', 'Fais un récapitulatif'];

function Assistant() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState('');
  const results = useRef(null);

  useEffect(() => {
    if (results.current) results.current.scrollTop = results.current.scrollHeight;
  }, [messages, busy]);

  async function send(message) {
    const question = message.trim();
    if (!question || busy) return;
    setInput('');
    setFailure('');
    setBusy(true);
    setMessages(items => [...items, { type: 'user', text: question }]);
    try {
      const reply = await api('/chat', { method: 'POST', body: { message: question } });
      setMessages(items => [...items, { type: 'assistant', text: reply.answer, sources: reply.sources }]);
    } catch (cause) {
      setFailure(cause.message);
      setInput(question);
    } finally {
      setBusy(false);
    }
  }

  return <>
    <PageHeading title="Assistant" description="Interrogez vos bénéficiaires et vos virements en lecture seule." />
    <section className="surface chat" aria-label="Conversation bancaire">
      <header className="surface-head">
        <div className="chat-heading"><span className="chat-icon"><Bot size={23} /></span>
          <div><h2>Assistant Rivage</h2><p>Sources métier via MCP</p></div>
        </div>
      </header>
      <div className="conversation" ref={results} role="log" aria-label="Messages">
        {!messages.length && <div className="chat-start">
          <span className="chat-icon"><Bot size={27} /></span><p>Que souhaitez-vous consulter ?</p>
        </div>}
        {messages.map((item, index) => <article className={`message ${item.type}`} key={index} aria-label={item.type === 'user' ? 'Votre message' : 'Réponse de l’assistant'}>
          <p>{item.text}</p>
          {item.sources?.length > 0 && <ul className="sources" aria-label="Outils consultés">{item.sources.map(source => <li key={source}><ArrowDownLeft size={13} />{source}</li>)}</ul>}
        </article>)}
        {busy && <p className="helper" role="status">Consultation en cours…</p>}
      </div>
      <div className="chat-footer">
        {failure && <div className="alert" role="alert"><CircleAlert size={18} /><span>{failure}</span></div>}
        <div className="prompts">{prompts.map(prompt => <button type="button" key={prompt} disabled={busy} onClick={() => send(prompt)}>{prompt}</button>)}</div>
        <form className="chat-form" onSubmit={event => { event.preventDefault(); send(input); }}>
          <input aria-label="Votre question" placeholder="Écrivez votre question…" value={input} maxLength={500} onChange={event => setInput(event.target.value)} />
          <button className="button primary" type="submit" disabled={busy || !input.trim()}><Send size={17} /><span>Envoyer</span></button>
        </form>
      </div>
    </section>
  </>;
}
