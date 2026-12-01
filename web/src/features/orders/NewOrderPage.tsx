import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Button,
  Card,
  CardContent,
  MenuItem,
  Skeleton,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Controller, useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { ApiError } from '../../api/http';
import { ordersApi } from '../../api/ordersApi';
import { queryKeys } from '../../api/queryKeys';
import { ErrorState } from '../../components/States';
import { formatMoney } from '../../utils/format';

const schema = z.object({
  customerId: z
    .string()
    .trim()
    .regex(/^NT-\d{6}$/, 'Use the customer number format NT-123456'),
  phoneNumber: z
    .string()
    .trim()
    .regex(/^(\+359|0)8[789]\d{7}$/, 'Enter a Bulgarian mobile number, e.g. 0888123456'),
  planCode: z.string().min(1, 'Choose a plan'),
});

type FormValues = z.infer<typeof schema>;

const fields = ['customerId', 'phoneNumber', 'planCode'] as const;

export function NewOrderPage() {
  const navigate = useNavigate();
  const plans = useQuery({ queryKey: queryKeys.plans, queryFn: ordersApi.plans });
  const { control, handleSubmit, setError } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { customerId: '', phoneNumber: '', planCode: '' },
  });

  const placeOrder = useMutation({
    mutationFn: ordersApi.place,
    onSuccess: (accepted) => navigate(`/orders/${accepted.orderId}`),
    onError: (error) => {
      const errors = error instanceof ApiError ? error.problem.errors : undefined;
      fields.forEach((field) => {
        const message = errors?.[field];
        if (message) {
          setError(field, { message });
        }
      });
    },
  });

  const submit = handleSubmit((values) => placeOrder.mutate(values));
  const serverMessage =
    placeOrder.error instanceof ApiError && !placeOrder.error.problem.errors
      ? placeOrder.error.message
      : null;

  return (
    <Stack spacing={3} sx={{ maxWidth: 640 }}>
      <div>
        <Typography variant="h4">New order</Typography>
        <Typography color="text.secondary">
          Order a plan for a customer. The order is accepted at once and then travels through
          billing, provisioning and notification.
        </Typography>
      </div>
      <Card>
        <CardContent>
          {plans.isError ? (
            <ErrorState message="Plans could not be loaded." onRetry={() => void plans.refetch()} />
          ) : (
            <Stack component="form" spacing={2.5} onSubmit={submit} noValidate>
              <Controller
                name="customerId"
                control={control}
                render={({ field, fieldState }) => (
                  <TextField
                    {...field}
                    label="Customer number"
                    placeholder="NT-100201"
                    error={Boolean(fieldState.error)}
                    helperText={
                      fieldState.error?.message ??
                      'Customer numbers ending in 9 fail the credit check on plans above 40 EUR'
                    }
                  />
                )}
              />
              <Controller
                name="phoneNumber"
                control={control}
                render={({ field, fieldState }) => (
                  <TextField
                    {...field}
                    label="Phone number"
                    placeholder="0888123456"
                    error={Boolean(fieldState.error)}
                    helperText={
                      fieldState.error?.message ??
                      'Numbers starting with 0899 are reserved and fail activation'
                    }
                  />
                )}
              />
              {plans.isPending ? (
                <Skeleton variant="rounded" height={56} />
              ) : (
                <Controller
                  name="planCode"
                  control={control}
                  render={({ field, fieldState }) => (
                    <TextField
                      {...field}
                      select
                      label="Plan"
                      error={Boolean(fieldState.error)}
                      helperText={fieldState.error?.message ?? ' '}
                    >
                      {plans.data?.map((plan) => (
                        <MenuItem key={plan.code} value={plan.code}>
                          {plan.name} · {formatMoney(plan.monthlyPrice)} / month · {plan.dataGb} GB
                        </MenuItem>
                      ))}
                    </TextField>
                  )}
                />
              )}
              {serverMessage && <Alert severity="error">{serverMessage}</Alert>}
              <div>
                <Button type="submit" variant="contained" disabled={placeOrder.isPending}>
                  {placeOrder.isPending ? 'Placing order…' : 'Place order'}
                </Button>
              </div>
            </Stack>
          )}
        </CardContent>
      </Card>
    </Stack>
  );
}
