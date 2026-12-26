import { render, screen, act } from '@testing-library/react';
import axios from 'axios';
import ResultCard from './ResultCard';

jest.mock('axios', () => ({ get: jest.fn() }));

const result = (labels) => ({ image: { storagePath: 'u/1_cat.png' }, labels });

test('shows a percentage only when the model gave a score', async () => {
  // Set here: react-scripts resets mocks before each test.
  axios.get.mockResolvedValue({ data: '/signed-link' });
  await act(async () => {
    render(<ResultCard result={result([
      { name: 'Scored', confidence: 91.25 },
      { name: 'FromUpload', confidence: null },
      { name: 'FromHistory', confidence: NaN },
    ])} />);
  });

  expect(screen.getAllByRole('listitem').map((li) => li.textContent))
    .toEqual(['Scored — 91.3%', 'FromUpload', 'FromHistory']);
});
