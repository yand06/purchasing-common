# purchasing-common

Shared library for the purchasing microservices: constants, response envelope,
exception handling, i18n, the audit-log Kafka DTO and Kafka configuration.

## Local development

Install into the local Maven repository before building any service:

```powershell
mvn clean install
```

## Consumer setup

Services resolve this library from JitPack:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
```

```xml
<dependency>
    <groupId>com.github.yand06</groupId>
    <artifactId>purchasing-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

Tag a release (`1.0.0`, `1.0.1`, ...) so that JitPack can build it.

## Requirements

- Java 21
- Spring Boot 3.5.x (BOM imported, not inherited)
