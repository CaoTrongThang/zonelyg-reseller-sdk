import type { RateLimitInfo } from './types.js'

export class ZonelyGError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'ZonelyGError'
  }
}

export class ZonelyGApiError extends ZonelyGError {
  readonly code: string
  readonly httpStatus: number
  readonly retryable: boolean
  readonly rateLimit: RateLimitInfo

  constructor(params: {
    code: string
    message: string
    httpStatus: number
    retryable: boolean
    rateLimit: RateLimitInfo
  }) {
    super(`[${params.code}] ${params.message}`)
    this.name = 'ZonelyGApiError'
    this.code = params.code
    this.httpStatus = params.httpStatus
    this.retryable = params.retryable
    this.rateLimit = params.rateLimit
  }
}

export class ZonelyGTimeoutError extends ZonelyGError {
  constructor(message: string) {
    super(message)
    this.name = 'ZonelyGTimeoutError'
  }
}

export class ZonelyGWebhookSignatureError extends ZonelyGError {
  constructor(message: string) {
    super(message)
    this.name = 'ZonelyGWebhookSignatureError'
  }
}
