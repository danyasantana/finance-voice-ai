const currencyFormatters = new Map<string, Intl.NumberFormat>();

export function formatCurrency(amount: number, currency = 'BRL'): string {
  let formatter = currencyFormatters.get(currency);

  if (!formatter) {
    formatter = new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency,
    });
    currencyFormatters.set(currency, formatter);
  }

  return formatter.format(amount);
}

export function formatDate(isoDate?: string | null): string {
  if (!isoDate) {
    return '—';
  }

  const date = new Date(`${isoDate}T00:00:00`);

  if (Number.isNaN(date.getTime())) {
    return isoDate;
  }

  return new Intl.DateTimeFormat('pt-BR').format(date);
}

export function todayIso(): string {
  const today = new Date();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${today.getFullYear()}-${month}-${day}`;
}

export function currentMonthIso(): string {
  return todayIso().slice(0, 7);
}

export function monthInputToIso(value: string): string | null {
  const match = /^(\d{2})-(\d{4})$/.exec(value.trim());

  if (!match) {
    return null;
  }

  const month = Number(match[1]);
  const year = Number(match[2]);

  if (month < 1 || month > 12 || year < 2000 || year > 2100) {
    return null;
  }

  return `${match[2]}-${match[1]}`;
}

export function monthIsoToInput(value: string): string {
  const match = /^(\d{4})-(\d{2})$/.exec(value.trim());

  if (!match) {
    return value;
  }

  return `${match[2]}-${match[1]}`;
}

export function monthLabel(monthIso: string): string {
  const match = /^(\d{4})-(\d{2})$/.exec(monthIso);

  if (!match) {
    return monthIso;
  }

  const date = new Date(Date.UTC(Number(match[1]), Number(match[2]) - 1, 1));
  const formatted = new Intl.DateTimeFormat('pt-BR', {
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(date);

  return formatted.replace('.', '');
}

export function monthLabelLong(monthIso: string): string {
  const match = /^(\d{4})-(\d{2})$/.exec(monthIso);

  if (!match) {
    return monthIso;
  }

  const date = new Date(Date.UTC(Number(match[1]), Number(match[2]) - 1, 1));
  return new Intl.DateTimeFormat('pt-BR', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(date);
}
