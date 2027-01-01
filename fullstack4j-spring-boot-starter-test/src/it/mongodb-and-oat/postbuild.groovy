// the system document shows what each component keeps, read from the MongoDB documents the build compiled
def ordering = new File(basedir, 'target/fullstack4j-docs/ordering.html').text
assert ordering.contains('<svg class="diagram data"') : 'no data diagram'
assert ordering.contains('<code>Order</code></th><td>Customer (text), Amount (number)</td>')
return true
