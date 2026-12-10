import Decimal from 'decimal.js'

export interface DecimalRules {
  required?: boolean
  allowNegative?: boolean
  precision?: number
  min?: string
  max?: string
}

/** 合法值使用 Decimal String；非法或尚未编辑完成的输入保留原文和输入语言。 */
export type DecimalDraft = string | { raw: string; locale: string }

export function isCanonicalDecimal(value: string): value is Intl.StringNumericLiteral {
  return /^-?\d+(?:\.\d+)?$/.test(value)
}

export function validDecimal(value: DecimalDraft, rules: DecimalRules = {}): value is string {
  if (typeof value !== 'string') return false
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
  const group = parts.find((part) => part.type === 'group')?.value
  const minus = symbol('minusSign', '-')
  const digits = Array.from({ length: 10 }, (_, value) => format.format(value))
  const replaceDigits = (value: string) =>
    digits.reduce((result, digit, index) => result.replaceAll(digit, String(index)), value)

  function parse(input: string): DecimalDraft {
    const text = input.trim().replace(/[\u061c\u200e\u200f]/g, '')
    const normalized = replaceDigits(text).replaceAll(minus, '-')
    const invalid = () => ({ raw: input, locale })
    if (!normalized) return ''

    // 只接受当前输入语言的十进制符号；分组只允许出现在整数部分。
    const [integer = '', fraction, ...rest] = normalized.split(decimal)
    if (rest.length || (fraction !== undefined && !/^\d+$/.test(fraction))) return invalid()
    const negative = integer.startsWith('-')
    const unsigned = negative ? integer.slice(1) : integer
    const ungrouped = group ? unsigned.replaceAll(group, '') : unsigned
    if (!/^\d+$/.test(ungrouped)) return invalid()

    if (group && unsigned.includes(group)) {
      const expected = format
        .formatToParts(BigInt(ungrouped))
        .filter((part) => part.type === 'integer' || part.type === 'group')
        .map((part) => part.value)
        .join('')
      if (unsigned !== replaceDigits(expected)) return invalid()
    }

    return (negative ? '-' : '') + ungrouped + (fraction === undefined ? '' : '.' + fraction)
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
