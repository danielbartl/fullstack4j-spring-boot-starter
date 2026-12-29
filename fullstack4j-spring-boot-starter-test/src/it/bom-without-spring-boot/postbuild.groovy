// The BOM must not manage what Spring Boot manages: it would override the versions of the
// application's own spring-boot-starter-parent.
def log = new File(basedir, 'build.log').text
def missingVersion = { String artifact -> log.contains("'dependencies.dependency.version' for ${artifact}:jar is missing") }

def springBoots = [
	'org.springframework.boot:spring-boot',
	'org.springframework:spring-core',
	'org.springframework.data:spring-data-commons',
	'org.springframework.security:spring-security-core',
	'tools.jackson.core:jackson-databind',
	'io.micrometer:micrometer-core',
	'io.netty:netty-common',
]
def managed = springBoots.findAll { !missingVersion(it) }
assert managed.isEmpty() : "fullstack4j-dependencies manages versions that are Spring Boot's:\n${managed.join('\n')}"

// while it does manage its own
def own = [
	'dev.jbaby:fullstack4j-spring-boot-starter',
	'org.springframework.modulith:spring-modulith-starter-core',
	'org.apache.wicket:wicket-core',
]
def unmanaged = own.findAll { missingVersion(it) }
assert unmanaged.isEmpty() : "fullstack4j-dependencies doesn't manage:\n${unmanaged.join('\n')}"
