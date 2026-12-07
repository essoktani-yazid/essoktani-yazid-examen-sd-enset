export const statuses = {
  PENDING: 'En attente',
  EXECUTED: 'Exécuté',
  REJECTED: 'Rejeté',
  CANCELED: 'Annulé',
};

export const transferTypes = { NORMAL: 'Normal', INSTANT: 'Instantané' };
export const personTypes = { INDIVIDUAL: 'Personne physique', LEGAL_ENTITY: 'Personne morale' };
export const demoSourceRib = '123456789012345678901428';

const amounts = new Intl.NumberFormat('fr-MA', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const dates = new Intl.DateTimeFormat('fr-MA', {
  day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Africa/Casablanca',
});

export function formatAmount(amount) {
  return `${amounts.format(amount)} DH`;
}

export function formatDate(date) {
  return dates.format(new Date(date));
}

export function summarize(beneficiaries, transfers) {
  const executedCentimes = transfers.filter(item => item.status === 'EXECUTED')
    .reduce((total, item) => total + Math.round(item.amount * 100), 0);
  return {
    beneficiaries: beneficiaries.length,
    pending: transfers.filter(item => item.status === 'PENDING').length,
    executedAmount: executedCentimes / 100,
  };
}

export class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export async function api(path, { method = 'GET', body, signal } = {}) {
  const response = await fetch(`/api${path}`, {
    method,
    signal,
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const payload = await response.json().catch(() => null);
  if (!response.ok) {
    throw new HttpError(response.status, payload?.detail || `Service indisponible (HTTP ${response.status}).`);
  }
  return payload;
}

export async function awaitProjection(path, predicate = item => Boolean(item)) {
  for (let attempt = 0; attempt < 16; attempt += 1) {
    try {
      const item = await api(path);
      if (predicate(item)) return item;
    } catch (error) {
      if (error.status !== 404) throw error;
    }
    await new Promise(resolve => setTimeout(resolve, 350));
  }
  return null;
}
