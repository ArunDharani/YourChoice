import test from 'node:test'
import assert from 'node:assert/strict'
import { cartCount, cartSubtotal, effectivePrice, formatPrice } from '../src/storefrontUtils.js'

test('effectivePrice prefers the discounted special price', () => {
  assert.equal(effectivePrice({ price: 100, specialPrice: 75 }), 75)
  assert.equal(effectivePrice({ price: 100 }), 100)
})

test('cartCount totals quantities and ignores invalid quantities', () => {
  assert.equal(cartCount([{ quantity: 2 }, { quantity: 3 }, { quantity: 'bad' }]), 5)
})

test('cartSubtotal uses sale prices and quantities', () => {
  assert.equal(cartSubtotal([
    { price: 100, specialPrice: 75, quantity: 2 },
    { price: 10, quantity: 1 },
  ]), 160)
})

test('formatPrice formats in the requested currency', () => {
  assert.equal(formatPrice(12.5), '$12.50')
  assert.equal(formatPrice(12.5, 'EUR'), '€12.50')
})