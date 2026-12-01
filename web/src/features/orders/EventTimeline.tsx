import { Box, Chip, Stack, Typography } from '@mui/material';
import type { EventView } from '../../types/order';
import { formatDateTime, humanize } from '../../utils/format';

type Tone = 'neutral' | 'success' | 'warning' | 'error';

const tones: Record<string, Tone> = {
  PaymentCompleted: 'success',
  ServiceActivated: 'success',
  PaymentFailed: 'error',
  ActivationFailed: 'error',
  RefundRequested: 'warning',
  PaymentRefunded: 'warning',
};

const dotColors: Record<Tone, string> = {
  neutral: 'grey.400',
  success: 'success.main',
  warning: 'warning.main',
  error: 'error.main',
};

export function EventTimeline({ events }: { events: EventView[] }) {
  return (
    <Box component="ol" aria-label="Order events" sx={{ listStyle: 'none', m: 0, p: 0 }}>
      {events.map((event, index) => (
        <Box
          component="li"
          key={event.eventId}
          sx={{ display: 'grid', gridTemplateColumns: '24px 1fr', columnGap: 2 }}
        >
          <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <Box
              sx={{
                width: 12,
                height: 12,
                mt: 0.75,
                borderRadius: '50%',
                bgcolor: dotColors[tones[event.eventType] ?? 'neutral'],
              }}
            />
            {index < events.length - 1 && (
              <Box sx={{ flex: 1, width: 2, bgcolor: 'divider', my: 0.5 }} />
            )}
          </Box>
          <Box sx={{ pb: 3 }}>
            <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap" useFlexGap>
              <Typography fontWeight={600}>{humanize(event.eventType)}</Typography>
              <Chip size="small" variant="outlined" label={event.sourceService} />
              <Typography variant="body2" color="text.secondary">
                {formatDateTime(event.occurredAt)}
              </Typography>
            </Stack>
            <Box
              component="dl"
              sx={{
                m: 0,
                mt: 0.5,
                display: 'grid',
                gridTemplateColumns: 'max-content 1fr',
                columnGap: 2,
                rowGap: 0.25,
              }}
            >
              {Object.entries(event.details).map(([name, value]) => (
                <Box key={name} sx={{ display: 'contents' }}>
                  <Typography component="dt" variant="body2" color="text.secondary">
                    {humanize(name)}
                  </Typography>
                  <Typography component="dd" variant="body2" sx={{ m: 0, wordBreak: 'break-all' }}>
                    {value}
                  </Typography>
                </Box>
              ))}
            </Box>
          </Box>
        </Box>
      ))}
    </Box>
  );
}
