// the system document was written at the end of the test run, from the briefs, the spec and the tests
def docs = new File(basedir, 'target/fullstack4j-docs')
def index = new File(docs, 'index.html')
assert index.isFile() : "no system document at ${index}"
def overview = index.text
assert overview.contains('<h1>Clinic</h1>')
assert overview.contains('<a href="visits.html">Visits</a>')
assert overview.contains('1 of 1 proved')
assert overview.contains('chip planned') : 'billing, in the system brief only, is planned'
def visits = new File(docs, 'visits.html').text
assert visits.contains('<span class="chip proved">proved</span> <span class="id">R1.1</span>')
assert new File(docs, 'gaps.html').text.contains('<a href="billing.html">Billing</a>')
return true
