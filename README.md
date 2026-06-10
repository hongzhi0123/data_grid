# Data Grid Comparison — Hazelcast vs Infinispan

Java Maven projects comparing Hazelcast and Infinispan as distributed data grids on OpenShift. Multiple pods share ~10,000 company records (id, name, country, permissions), refreshed every 12 hours via a CronJob.

## Project Structure

```
data-grid-comparison/
├── pom.xml                                  # Parent POM (Java 17, Spring Boot 3.2.5)
├── company-model/                           # Shared POJO + backup utility
│   └── src/main/java/com/example/model/
│       ├── CompanyRecord.java               # id, name, country, List<String> permissions
│       └── backup/BackupManager.java        # Atomic JSON save/load for cold-start recovery
├── hazelcast/
│   ├── hazelcast-service/                   # Spring Boot web + embedded Hazelcast
│   │   └── src/main/java/com/example/hazelcast/
│   │       ├── HazelcastServiceApplication.java
│   │       ├── HazelcastBackupRestorer.java       # @PostConstruct restore from backup
│   │       ├── controller/CompanyController.java  # REST: GET, GET/{id}, GET/country/{country}
│   │       └── repository/CompanyRepository.java  # IMap wrapper
│   └── hazelcast-loader/                    # CronJob: download → populate map
│       └── src/main/java/com/example/hazelcast/loader/
│           ├── HazelcastLoaderApplication.java    # CommandLineRunner + backup save
│           └── DataDownloader.java                # HTTP fetch or mock 10k records
├── infinispan/
│   ├── infinispan-service/                  # Spring Boot web + embedded Infinispan
│   │   └── src/main/java/com/example/infinispan/
│       ├── InfinispanServiceApplication.java
│       ├── InfinispanBackupRestorer.java
│       ├── config/InfinispanConfig.java           # EmbeddedCacheManager @Bean
│       ├── controller/CompanyController.java      # REST identical to hazelcast
│       └── repository/CompanyRepository.java      # Cache wrapper
│   └── infinispan-loader/                   # CronJob: download → populate cache
│       └── src/main/java/com/example/infinispan/loader/
│           ├── InfinispanLoaderApplication.java
│           ├── InfinispanLoaderConfig.java
│           └── DataDownloader.java
└── kubernetes/
    ├── backup-pvc.yaml                     # Shared PVC for all pods
    ├── hazelcast-service-deployment.yaml
    ├── hazelcast-loader-cronjob.yaml
    ├── infinispan-service-deployment.yaml
    └── infinispan-loader-cronjob.yaml
```

## Key Design Decisions

- **Embedded mode** (not client-server): service pods auto-discover each other and form a peer-to-peer cluster using multicast (local) or Kubernetes API (OpenShift). The loader joins the cluster temporarily, inserts data, then exits — data persists via automatic rebalancing to remaining nodes.
- **No separate server cluster** required for testing. Both approaches work out of the box without OpenShift.
- **Data downloader**: defaults to generating 10,000 mock companies with random names, countries (DE/AT/CH/FR/…), and permissions (READ/WRITE/ADMIN/…). Set `data.source.url` in `application.yml` to point to a real CSV endpoint (`id,name,country,perm1;perm2`).
- **Refresh cycle**: a Kubernetes CronJob (`0 */12 * * *`) triggers the loader, which clears the map/cache and repopulates it from the data source.
- **Health probes**: both services expose Spring Boot Actuator with liveness/readiness endpoints for OpenShift.
- **Cold-start backup**: after every refresh the loader writes a JSON backup file to a shared PVC. On startup, each service checks if the cache is empty and the backup file exists; if so, it loads records via `putIfAbsent` (cluster-safe). This means a full cluster crash recovers automatically within seconds of the first pod restart — no need to wait for the next CronJob.

## How to Test Locally

### Prerequisites

- Java 17+
- Maven 3.8+

### Build

```powershell
mvn clean package -DskipTests
```

### Run Hazelcast

**Terminal 1 — service instance 1:**
```powershell
java -jar hazelcast/hazelcast-service/target/hazelcast-service-1.0.0-SNAPSHOT.jar --server.port=8080
```

**Terminal 2 — service instance 2:**
```powershell
java -jar hazelcast/hazelcast-service/target/hazelcast-service-1.0.0-SNAPSHOT.jar --server.port=8081
```

**Terminal 3 — loader (populates data, exits):**
```powershell
java -jar hazelcast/hazelcast-loader/target/hazelcast-loader-1.0.0-SNAPSHOT.jar
```

**Query:**
```powershell
curl http://localhost:8080/api/companies/count
curl http://localhost:8080/api/companies
curl http://localhost:8080/api/companies/DE
```

### Run Infinispan

Same steps, just replace `hazelcast` with `infinispan` in all paths.

```powershell
java -jar infinispan/infinispan-service/target/infinispan-service-1.0.0-SNAPSHOT.jar --server.port=8082
java -jar infinispan/infinispan-loader/target/infinispan-loader-1.0.0-SNAPSHOT.jar
```

You can run both approaches simultaneously on different ports — they use different cluster names (`company-data-grid` vs JGroups cache manager name), so they won't interfere.

## Key Differences

| Aspect | Hazelcast | Infinispan |
|---|---|---|
| **Configuration** | XML (`hazelcast.xml`) in resources, auto-discovered by `HazelcastAutoConfiguration` | Programmatic `@Bean` in `InfinispanConfig.java` using builder API |
| **Cluster discovery** | Built-in multicast (local) / Kubernetes (OpenShift), configured in XML | JGroups UDP stack (local) / KUBE_PING (OpenShift), configured in code |
| **Data API** | `HazelcastInstance.getMap("companies")` returns `IMap<K, V>` | `EmbeddedCacheManager.getCache("companies")` returns `Cache<K, V>` |
| **Serialization** | `java.io.Serializable` — works out of the box | `java.io.Serializable` — requires `encoding().mediaType("application/x-java-object")` |
| **Spring Boot integration** | Via `hazelcast-spring` → auto-configures `HazelcastInstance` | Manual `@Bean` for `EmbeddedCacheManager` (starter available but not required) |
| **API maturity** | Stable, no deprecation warnings in current version | `DefaultCacheManager(GlobalConfiguration, Configuration)` deprecated in 14.x (still works) |
| **Kubernetes discovery** | Built into core (`hazelcast` artifact) since 4.x | Requires `jgroups-kubernetes` dependency + custom JGroups stack config |
| **Local testing** | Auto-discovers `hazelcast.xml`, Spring Boot creates `HazelcastInstance` bean automatically | Manual `@Bean` for `EmbeddedCacheManager`, needs `infinispan-core` dependency |
| **K8s ecosystem maturity** | Mature operator/Helm ecosystem, K8s-native from early on | Operator exists but is heavier, more suited for client-server topology |
| **Learning curve** | Lower — simpler config, one XML file | Higher — multiple builder classes, JGroups stack config |

## Recommendation

For this use case (embedded data grid, ~10K records, read-heavy, write-every-12h, OpenShift), **Hazelcast is the recommended choice** because:

- **Lower operational complexity** — one XML config file vs programmatic builders + JGroups stack wiring. Kubernetes discovery is built into the core artifact since 4.x; no extra dependencies needed.
- **Cleaner Spring Boot integration** — `hazelcast-spring` auto-configures the `HazelcastInstance` bean from a classpath `hazelcast.xml` without any manual `@Bean` definitions.
- **No deprecation noise** — the API surface used here is stable. Infinispan 14.x deprecates the `DefaultCacheManager` constructor this project relies on.
- **Smaller dependency footprint** — Hazelcast core + spring vs Infinispan core + JGroups + optional kubernetes extras.

Both handle the technical requirements equally well (distribution, failover, putIfAbsent for safe restore). The deciding factor is operational simplicity.

**Infinispan is the better choice** when you need features beyond this use case: transactions across multiple caches, Hot Rod protocol for polyglot clients, server-side scripting, or cross-site replication. For a straightforward embedded grid on OpenShift, Hazelcast offers a simpler path.

## OpenShift Deployment

1. Push the built images to your registry (e.g., `image-registry.openshift-image-registry.svc:5000/`)
2. Update the `image:` fields in the YAML manifests under `kubernetes/`
3. For Hazelcast: enable `<kubernetes enabled="true"/>` in `hazelcast.xml` (remove or disable multicast)
4. For Infinispan: enable KUBE_PING JGroups stack (see commented code in `InfinispanConfig.java`)
5. Create the shared PVC: `oc apply -f kubernetes/backup-pvc.yaml`
6. Apply deployments: `oc apply -f kubernetes/hazelcast-service-deployment.yaml`
7. Apply CronJobs: `oc apply -f kubernetes/hazelcast-loader-cronjob.yaml`
