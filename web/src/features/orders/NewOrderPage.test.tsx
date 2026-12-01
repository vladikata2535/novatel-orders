import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../api/http';
import { ordersApi } from '../../api/ordersApi';
import { plans } from '../../test/fixtures';
import { renderWithProviders } from '../../test/renderWithProviders';
import { NewOrderPage } from './NewOrderPage';

vi.mock('../../api/ordersApi', () => ({
  ordersApi: { plans: vi.fn(), place: vi.fn() },
}));

describe('NewOrderPage', () => {
  beforeEach(() => {
    vi.mocked(ordersApi.plans).mockResolvedValue(plans);
    vi.mocked(ordersApi.place).mockReset();
  });

  it('shows a message for every invalid field and does not submit', async () => {
    const user = userEvent.setup();
    renderWithProviders(<NewOrderPage />);
    await screen.findByLabelText('Plan');

    await user.type(screen.getByLabelText('Customer number'), '12345');
    await user.type(screen.getByLabelText('Phone number'), '555');
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    expect(await screen.findByText('Use the customer number format NT-123456')).toBeInTheDocument();
    expect(
      screen.getByText('Enter a Bulgarian mobile number, e.g. 0888123456'),
    ).toBeInTheDocument();
    expect(screen.getByText('Choose a plan')).toBeInTheDocument();
    expect(ordersApi.place).not.toHaveBeenCalled();
  });

  it('places a valid order and opens its page', async () => {
    vi.mocked(ordersApi.place).mockResolvedValue({ orderId: 'order-1', status: 'PENDING' });
    const user = userEvent.setup();
    renderWithProviders(<NewOrderPage />);

    await user.type(screen.getByLabelText('Customer number'), 'NT-100201');
    await user.type(screen.getByLabelText('Phone number'), '0888123456');
    await user.click(await screen.findByLabelText('Plan'));
    await user.click(await screen.findByRole('option', { name: /Nova M/ }));
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    expect(await screen.findByText('Order page')).toBeInTheDocument();
    expect(vi.mocked(ordersApi.place).mock.calls[0]?.[0]).toEqual({
      customerId: 'NT-100201',
      phoneNumber: '0888123456',
      planCode: 'NOVA-M',
    });
  });

  it('shows field errors returned by the server', async () => {
    vi.mocked(ordersApi.place).mockRejectedValue(
      new ApiError({ status: 400, errors: { customerId: 'customer is blocked' } }),
    );
    const user = userEvent.setup();
    renderWithProviders(<NewOrderPage />);

    await user.type(screen.getByLabelText('Customer number'), 'NT-100201');
    await user.type(screen.getByLabelText('Phone number'), '0888123456');
    await user.click(await screen.findByLabelText('Plan'));
    await user.click(await screen.findByRole('option', { name: /Nova S/ }));
    await user.click(screen.getByRole('button', { name: 'Place order' }));

    expect(await screen.findByText('customer is blocked')).toBeInTheDocument();
  });
});
