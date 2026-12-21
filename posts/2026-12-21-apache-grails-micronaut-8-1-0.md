---
title: Apache Grails Micronaut 8.1.0 - Release Announcement
date: December 21, 2026
description: The Apache Grails community is excited to announce Apache Grails Micronaut 8.1.0, aligned with the Apache Grails 8.1.x line and updating Micronaut Platform BOM to 5.2.10.
author: James Fredley
image: grails-blog-index-3.png
---

# [%title]

[%author]

[%date]

Tags: #release #micronaut

[%description]

Apache Grails Micronaut 8.1.0 is published from the standalone [apache/grails-micronaut](https://github.com/apache/grails-micronaut) repository and aligns with the Apache Grails 8.1.x line.

## Highlights

* Updated Micronaut Platform BOM from `5.0.0` to `5.2.10`
* Aligned with Apache Grails 8.1.0 (`Spring Boot 4.1.3`, `Groovy 5.1.4`, `Gradle 9.9.4`, `Asset Pipeline 5.2.3`)
* Full change log since `8.0.0`: [v8.0.0...v8.1.0](https://github.com/apache/grails-micronaut/compare/v8.0.0...v8.1.0)

## Download Source Distribution and Release Notes

* [Apache Grails Downloads](/download.html) (listed under Apache Grails 8.1.x)
* [Apache Grails Micronaut 8.1.0 Release Notes](https://github.com/apache/grails-micronaut/releases/tag/v8.1.0)
* [Grails Micronaut Integration Guide](https://github.com/apache/grails-micronaut/blob/8.1.x/docs/micronaut.adoc)

## Requirements

* **JDK 25 or later** (Grails 8 applications that do not use Micronaut continue to run on Java 21)
* **Apache Grails 8.1.x**

## Published Maven Coordinates

All four artifacts are published to Maven Central at version `8.1.0`:

* `org.apache.grails:grails-micronaut`
* `org.apache.grails:grails-micronaut-bom`
* `org.apache.grails:grails-hibernate5-micronaut-bom`
* `org.apache.grails:grails-hibernate7-micronaut-bom`

## Using Apache Grails Micronaut 8.1.0

Apply one of the Grails Micronaut BOMs as an `enforcedPlatform` alongside `org.apache.grails:grails-micronaut`. Because `grails-micronaut` is versioned independently from `grails-core`, manage its version with its own property (for example, `grailsMicronautVersion=8.1.0`):

```groovy
dependencies {
    implementation enforcedPlatform("org.apache.grails:grails-micronaut-bom:$grailsMicronautVersion")
    implementation "org.apache.grails:grails-micronaut:$grailsMicronautVersion"
}
```

Use `org.apache.grails:grails-hibernate5-micronaut-bom` or `org.apache.grails:grails-hibernate7-micronaut-bom` when targeting the corresponding Hibernate generation.

## Community and Maintenance

The Apache Grails community welcomes contributors and end users of `grails-micronaut` to help maintain and evolve the integration. Reach out on the [dev@grails.apache.org](https://lists.apache.org/list.html?dev@grails.apache.org) mailing list, ask questions on [users@grails.apache.org](https://lists.apache.org/list.html?users@grails.apache.org), or join the [Grails Community Slack](https://slack.grails.org).
