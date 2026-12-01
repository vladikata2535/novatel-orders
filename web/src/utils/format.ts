const dateTime = new Intl.DateTimeFormat('en-GB', {
  day: '2-digit',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
});

const money = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' });

export function formatDateTime(value: string): string {
  return dateTime.format(new Date(value));
}

export function formatMoney(value: number): string {
  return money.format(value);
}

export function humanize(identifier: string): string {
  const words = identifier.replace(/([a-z0-9])([A-Z])/g, '$1 $2').toLowerCase();
  return words.charAt(0).toUpperCase() + words.slice(1);
}

export function shortId(id: string): string {
  return id.slice(0, 8).toUpperCase();
}
