/// # Ordering
/// > Customers order widgets, and the shop ships them.
///
/// ## Operations
/// - `place-order`: place an order (`Orders.place`)
///
/// ## Requirements
/// ### R1: Place an order
/// - R1.1 — When a customer places an order, the component shall keep it as open.
/// - R1.2 — If the order has no lines, then the component shall reject it
/// _(why: an empty order ships nothing)_.
///
/// ## Out of scope
/// - returns
@ApplicationModule
package com.acme.shop.ordering;
