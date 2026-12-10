import { describe, expect, it } from 'vitest'
import { decimalSymbols, validDecimal } from './decimal'

describe('Decimal String 本地化编辑', () => {
  it('区分德语分组与小数，不接受非法分组或混入小数部分的分组符', () => {
    const { parse } = decimalSymbols('de-DE')
    expect(parse('1.234,56')).toBe('1234.56')
    expect(parse('12,34')).toBe('12.34')
    for (const raw of ['12.34', '1.234,5.6', '1,2,3', '12.34,56', '1.234,']) {
      const draft = parse(raw)
      expect(draft).toEqual({ raw, locale: 'de-DE' })
      expect(validDecimal(draft)).toBe(false)
    }
  })

  it('保留精确十进制文本、空值、零和输入中的临时状态', () => {
    const { parse, edit } = decimalSymbols('en-US')
    const exact = '9007199254740993.000000000000000001'
    expect(parse('9,007,199,254,740,993.000000000000000001')).toBe(exact)
    expect(parse(edit(exact))).toBe(exact)
    expect(parse('')).toBe('')
    expect(parse('0')).toBe('0')
    expect(validDecimal('', { required: true })).toBe(false)
    expect(validDecimal('0', { required: true, min: '0' })).toBe(true)
    expect(validDecimal(parse('1.'))).toBe(false)
    expect(validDecimal(parse('-'))).toBe(false)
    expect(validDecimal(exact, { precision: 17 })).toBe(false)
    expect(validDecimal(exact, { precision: 18, min: '9007199254740993' })).toBe(true)
    expect(validDecimal('-0.01', { allowNegative: false })).toBe(false)
  })

  it('支持本地数字及印度式分组，不使用其他语言的符号兜底', () => {
    const arabic = decimalSymbols('ar-EG')
    expect(arabic.parse(arabic.edit('-1234.50'))).toBe('-1234.50')
    const indian = decimalSymbols('en-IN')
    expect(indian.parse('12,34,567.89')).toBe('1234567.89')
    expect(validDecimal(indian.parse('1,234,567.89'))).toBe(false)
    const french = decimalSymbols('fr-FR')
    expect(french.parse('12,34')).toBe('12.34')
    expect(validDecimal(french.parse('12.34'))).toBe(false)
  })
})
