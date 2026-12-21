import { expect, test } from 'vitest'
import { macFromUrl } from './device'
import { cleanPhone, clockTime, countdown, endTime, price } from './format'

test('phone numbers', () => {
  expect(cleanPhone('0712 345 678')).toBe('0712345678')
  expect(cleanPhone('+255712345678')).toBe('+255712345678')
  expect(cleanPhone('0812345678')).toBeNull()
  expect(cleanPhone('123')).toBeNull()
})

test('countdown and price', () => {
  expect(countdown(21_582)).toBe('05:59:42')
  expect(countdown(100_000)).toBe('27:46:40')
  expect(countdown(-5)).toBe('00:00:00')
  expect(price(1000)).toBe('TZS 1,000')
})

test('Swahili clock', () => {
  const at = (hour: number) => clockTime(new Date(2026, 0, 1, hour, 30), 'sw')
  expect(at(18)).toBe('saa 12:30 jioni')
  expect(at(7)).toBe('saa 1:30 asubuhi')
  expect(at(0)).toBe('saa 6:30 usiku')
  expect(at(13)).toBe('saa 7:30 mchana')
})

test('end day', () => {
  const now = new Date(2026, 11, 31, 23, 0)
  expect(endTime(new Date(2026, 11, 31, 23, 30), now, 'en')).toBe('today, 23:30')
  expect(endTime(new Date(2027, 0, 1, 5, 0), now, 'en')).toBe('tomorrow, 05:00')
  expect(endTime(new Date(2027, 0, 3, 5, 0), now, 'en')).toBe('3/1, 05:00')
})

test('MAC address from the router', () => {
  expect(macFromUrl('?mac=02:00:00:00:00:01&ip=1.2.3.4')).toBe('02:00:00:00:00:01')
  expect(macFromUrl('?mac=hello')).toBeNull()
  expect(macFromUrl('')).toBeNull()
})
