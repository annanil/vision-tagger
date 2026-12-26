import { render, screen, fireEvent } from '@testing-library/react';
import axios from 'axios';
import ShareControl from './ShareControl';
import SharedImage from './SharedImage';

jest.mock('axios', () => ({ get: jest.fn(), post: jest.fn() }));

test('creates a link that opens the share page', async () => {
  axios.post.mockResolvedValue({ data: { token: 'abc' } });
  render(<ShareControl imageId="img1" />);

  fireEvent.click(screen.getByRole('button', { name: 'Share' }));
  fireEvent.click(screen.getByRole('button', { name: 'Create link' }));

  expect((await screen.findByLabelText('Share link')).value)
    .toBe(`${window.location.origin}/?share=abc`);
  // No empty access code: the server would treat "" as a real code.
  expect(axios.post).toHaveBeenCalledWith('/api/images/img1/share', { expiresInHours: 24 });
});

test('asks for the access code, then shows the image', async () => {
  const forbidden = { response: { status: 403 } };
  axios.get
    .mockRejectedValueOnce(forbidden)
    .mockRejectedValueOnce(forbidden)
    .mockResolvedValueOnce({ data: { imageUrl: '/signed', description: 'Lunch', labels: [{ name: 'Food', confidence: '99.25' }] } });
  render(<SharedImage token="abc" />);

  const input = await screen.findByLabelText('Access code');
  fireEvent.change(input, { target: { value: 'nope' } });
  fireEvent.click(screen.getByRole('button', { name: 'View' }));
  await screen.findByText('That access code is not right.');

  fireEvent.change(input, { target: { value: 'right' } });
  fireEvent.click(screen.getByRole('button', { name: 'View' }));
  expect((await screen.findByRole('img')).getAttribute('src')).toBe('/signed');
  expect(screen.getByRole('listitem').textContent).toBe('Food — 99.3%');
  expect(axios.get).toHaveBeenLastCalledWith('/api/share/abc', { params: { code: 'right' } });
});

test('says so when the link has expired', async () => {
  axios.get.mockRejectedValue({ response: { status: 410 } });
  render(<SharedImage token="abc" />);
  await screen.findByText('This share link has expired.');
});
