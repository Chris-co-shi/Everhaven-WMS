import Decimal from 'decimal.js'

export interface DecimalRules {
  required?: boolean
  allowNegative?: boolean
  precision?: number
  min?: string
  max?: string
}

export function isCanonicalDecimal(value: string): value is Intl.StringNumericLiteral {
  return /^-?\d+(?:\.\d+)?$/.test(value)
}

export function validDecimal(value: string, rules: DecimalRules = {}): boolean {
  if (value === '') return !rules.required
  if (!isCanonicalDecimal(value)) return false
  if (rules.allowNegative === false && value.startsWith('-')) return false
  if (rules.precision !== undefined && (value.split('.')[1]?.length ?? 0) > rules.precision)
    return false
  const number = new Decimal(value)
  return (
    (rules.min === undefined || number.gte(rules.min)) &&
    (rules.max === undefined || number.lte(rules.max))
  )
}

export function decimalSymbols(locale: string) {
  const format = new Intl.NumberFormat(locale)
  const parts = format.formatToParts(-12345.6)
  const symbol = (type: Intl.NumberFormatPartTypes, fallback: string) =>
    parts.find((part) => part.type === type)?.value ?? fallback
  const decimal = symbol('decimal', '.')
  const group = symbol('group', ',')
  const minus = symbol('minusSign', '-')
  const digits = Array.from({ length: 10 }, (_, value) => format.format(value))
  const replaceDigits = (value: string) =>
    digits.reduce((result, digit, index) => result.replaceAll(digit, String(index)), value)

  function parse(input: string): string {
    const text = input.trim().replace(/[\u061c\u200e\u200f]/g, '')
    const normalized = replaceDigits(text).replaceAll(minus, '-')
    if (normalized.includes(group)) {
      const ungrouped = normalized.replaceAll(group, '').replace(decimal, '.')
      if (isCanonicalDecimal(ungrouped)) {
        const expected = format
          .formatToParts(BigInt(ungrouped.split('.')[0]!))
          .filter((part) => part.type === 'integer' || part.type === 'group')
          .map((part) => part.value)
          .join('')
        const integer = normalized.split(decimal)[0]!.replace(/^-/, '')
        if (integer === replaceDigits(expected)) return ungrouped
      }
      // 保留非法粘贴内容，避免不正确的分组转换成另一个数值。
      return text
    }
    const canonical = normalized.replace(decimal, '.')
    if (decimal !== '.' && normalized.includes('.') && normalized.includes(decimal)) return text
    return canonical
  }

  function edit(value: string) {
    if (!/^-?\d*(?:\.\d*)?$/.test(value)) return value
    return value
      .replace('.', decimal)
      .replace('-', minus)
      .replace(/\d/g, (digit) => digits[Number(digit)]!)
  }

  return { parse, edit }
}
