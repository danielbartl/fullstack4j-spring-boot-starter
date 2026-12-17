// Every rule has to name its violation in the build log.
def log = new File(basedir, 'build.log').text

def expected = [
	// the fullstack4j rules
	'com.example.shop.shared.Money is in component shared, which isn\'t named after a business capability',
	'com.example.shop.billing.BillingHelper is in the base package of billing',
	'com.example.shop.ordering.control.OrderService in control uses com.example.shop.ordering.boundary.OrdersPage in boundary',
	'com.example.shop.billing.control.Ledger uses com.example.shop.ordering.boundary.OrdersPage, the boundary of ordering',
	'com.example.shop.ordering.control.OrderService.ship(java.lang.String) is annotated with @Transactional, which belongs in the boundary',
	'Class <com.example.shop.billing.boundary.Note> does not reside in a package \'com.example.shop.*.entity..\'',
	'Field <com.example.shop.ordering.boundary.OrdersPage.repository> has type <com.example.shop.ordering.entity.OrderRepository>',
	'listens to com.example.shop.billing.entity.Invoice, which is a document',
	'creates com.example.shop.ordering.entity.OrderShipped, an event of ordering',
	'Field <com.example.shop.ordering.boundary.OrdersPage.lastShipped> has raw type a document, a JPA entity or a record that isn\'t Serializable',
	'com.example.shop.ordering.boundary.OrdersPage.refresh() is annotated with @Transactional',
	// Taikai's rules
	'Class <com.example.shop.ordering.control.OrderService> has name matching \'.*(Service|Impl|Manager|Creator|Control|Dto)\'',
	'com.example.shop.ordering.control.OrderService.events',
	'calls com.example.shop.ordering.control.OrderService.ship(java.lang.String)',
	'com.example.shop.ordering.OrdersTests.shipsOnce()',
]

def missing = expected.findAll { !log.contains(it) }
assert missing.isEmpty() : "Violations missing from the build log:\n${missing.join('\n')}"

// and nothing else: a rule that also flags correct code would raise the count
assert log.contains('Found 16 Taikai violations for 15 rules!')
