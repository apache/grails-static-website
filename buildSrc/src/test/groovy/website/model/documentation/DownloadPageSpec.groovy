/*
 *  Licensed to the Apache Software Foundation (ASF) under one
 *  or more contributor license agreements.  See the NOTICE file
 *  distributed with this work for additional information
 *  regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 *  "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */
package website.model.documentation

import java.nio.file.Path

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import spock.lang.Specification
import spock.lang.TempDir

class DownloadPageSpec extends Specification {

    @TempDir
    Path tempDir

    private File releasesFile(String yaml) {
        File f = tempDir.resolve('releases.yml').toFile()
        f.text = yaml
        f
    }

    void 'mainContent renders major and minor-scoped companions on the matching minor card only'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  '8':
    - artifactId: grails-publish
      version: '1.0.0'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
  '8.0':
    - artifactId: grails-micronaut
      version: '8.0.0'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
coreReleases:
  - version: 8.0.1
  - version: 8.1.0
'''.stripIndent())

        when:
            Document doc = Jsoup.parse(DownloadPage.mainContent(releases))
            Map<String, Element> cardsByHeading = doc.select('.guide-group').collectEntries { Element card ->
                [(card.selectFirst('h2').text()): card]
            }
            Element card80 = cardsByHeading['Latest Version (8.0.1) Documentation']
            Element card81 = cardsByHeading['Latest Version (8.1.0) Documentation']

        then:
            card80 != null
            card80.text().contains('Grails Publish Gradle Plugin 1.0.0 Source')
            card80.text().contains('Grails Micronaut Plugin 8.0.0 Source')
            card80.select('a[href="https://www.apache.org/dyn/closer.lua/grails/micronaut/8.0.0/sources/apache-grails-micronaut-8.0.0-src.zip?action=download"]').size() == 1
            card80.select('a[href="https://downloads.apache.org/grails/micronaut/8.0.0/sources/apache-grails-micronaut-8.0.0-src.zip.sha512"]').size() == 1
            card80.select('a[href="https://downloads.apache.org/grails/micronaut/8.0.0/sources/apache-grails-micronaut-8.0.0-src.zip.asc"]').size() == 1
            card80.select('a[href="https://github.com/apache/grails-micronaut/releases/tag/v8.0.0"]').size() == 1

            card81 != null
            card81.text().contains('Grails Publish Gradle Plugin 1.0.0 Source')
            !card81.text().contains('Grails Micronaut Plugin')
    }

    void 'mainContent renders an upcoming minor-line orphan card until a matching core release ships'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  '8.1':
    - artifactId: grails-micronaut
      version: '8.1.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
coreReleases:
  - version: 8.0.1
'''.stripIndent())

        when:
            Document doc = Jsoup.parse(DownloadPage.mainContent(releases))
            Element orphanCard = doc.select('.guide-group').find {
                it.selectFirst('h2')?.text() == 'Apache Grails 8.1 Plugins'
            }

        then:
            orphanCard != null
            orphanCard.text().contains('Grails Micronaut Plugin 8.1.0-M1 Source')
            orphanCard.select('a[href="https://github.com/apache/grails-micronaut/releases/tag/v8.1.0-M1"]').size() == 1
    }

    void 'mainContent keeps a shadowed prerelease minor companion discoverable when a higher prerelease exists'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  '8.1':
    - artifactId: grails-micronaut
      version: '8.1.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
  '8.2':
    - artifactId: grails-micronaut
      version: '8.2.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
coreReleases:
  - version: 8.0.1
  - version: 8.1.0-M1
  - version: 8.2.0-M1
'''.stripIndent())

        when:
            Document doc = Jsoup.parse(DownloadPage.mainContent(releases))
            Map<String, Element> cardsByHeading = doc.select('.guide-group').collectEntries { Element card ->
                [(card.selectFirst('h2').text()): card]
            }

        then:
            cardsByHeading['Milestone Version (8.2.0-M1) Documentation']?.text()?.contains('Grails Micronaut Plugin 8.2.0-M1 Source')
            cardsByHeading['Apache Grails 8.1 Plugins']?.text()?.contains('Grails Micronaut Plugin 8.1.0-M1 Source')
    }
}
