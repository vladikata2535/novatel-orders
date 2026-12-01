import { ThemeProvider } from '@mui/material';
import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { orderIn } from '../../test/fixtures';
import { theme } from '../../theme';
import { OrderDetailsView } from './OrderDetailsView';

function renderOrder(status: 'ACTIVE' | 'REJECTED' | 'REFUNDED') {
  render(
    <ThemeProvider theme={theme}>
      <OrderDetailsView order={orderIn(status)} />
    </ThemeProvider>,
  );
  return within(screen.getByRole('list', { name: 'Order events' }))
    .getAllByRole('listitem')
    .map((item) => item.querySelector('p')?.textContent);
}

describe('OrderDetailsView', () => {
  it('shows an activated order as successful with its full timeline', () => {
    const events = renderOrder('ACTIVE');

    expect(screen.getByText('ACTIVE')).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent('The plan is active');
    expect(events).toEqual(['Order created', 'Payment completed', 'Service activated']);
    expect(screen.getByText('89359010000000000039')).toBeInTheDocument();
  });

  it('shows a rejected order with the billing failure', () => {
    const events = renderOrder('REJECTED');

    expect(screen.getByText('REJECTED')).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent('Billing rejected the payment');
    expect(events).toEqual(['Order created', 'Payment failed']);
    expect(screen.getByText('CREDIT_CHECK_FAILED')).toBeInTheDocument();
  });

  it('shows a refunded order with the compensation steps', () => {
    const events = renderOrder('REFUNDED');

    expect(screen.getByText('REFUNDED')).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent('payment was refunded');
    expect(events).toEqual([
      'Order created',
      'Payment completed',
      'Activation failed',
      'Refund requested',
      'Payment refunded',
    ]);
    expect(screen.getByText('PENDING → PAID → FAILED → REFUNDED')).toBeInTheDocument();
  });
});
