import { render, screen } from '@testing-library/react';
import App from './App';

test('asks a signed-out visitor to log in', () => {
  localStorage.clear();
  render(<App />);

  expect(screen.getByRole('heading', { name: 'VisionTagger' })).toBeInTheDocument();
  expect(screen.getByPlaceholderText('Password')).toBeInTheDocument();
});
