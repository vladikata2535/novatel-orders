import { Button, Stack, Typography } from '@mui/material';
import { Link } from 'react-router-dom';

export function NotFound() {
  return (
    <Stack spacing={2} alignItems="flex-start">
      <Typography variant="h4">Page not found</Typography>
      <Typography color="text.secondary">The page you opened does not exist.</Typography>
      <Button variant="contained" component={Link} to="/orders">
        Back to orders
      </Button>
    </Stack>
  );
}
