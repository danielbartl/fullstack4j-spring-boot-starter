# Shop — system brief

## System
- name: `shop`
- mission: let customers order widgets and get them shipped
- vision: every order arrives

## Actors
- primary: a customer — orders widgets

## Capabilities
1. `ordering` — new — a customer orders widgets; the system ships them.
2. `billing` — new — a customer gets an invoice for every shipped order.

## Interactions
- `billing` relies on `ordering` for the shipped orders

## Language
- Order — what a customer bought; owned by `ordering`

## Invariants
- an order ships once

## Decisions
- record: one invoice per order _(rejected: monthly invoices)_

## Open issues
- may a customer cancel a shipped order?
