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

import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Path

/**
 * Verifies the multi-major helpers introduced for the multi-version downloads
 * /documentation page redesign: latestStablePerMinorLine, latestPreReleasePerMajor,
 * highestStablePerMajor, and activeMinorLines.
 */
class SiteMapSpec extends Specification {

    @TempDir
    Path tempDir

    private File releasesFile(String yaml) {
        File f = tempDir.resolve('releases.yml').toFile()
        f.text = yaml
        f
    }

    void 'latestStablePerMinorLine groups by major.minor and picks highest patch per line'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
  - version: 7.0.5
  - version: 7.0.10
  - version: 7.1.0
'''.stripIndent())

        when:
            Map<String, ReleaseVersion> result = SiteMap.latestStablePerMinorLine(releases)

        then:
            result.keySet() as List == ['7.1', '7.0']
            result['7.0'].versionText == '7.0.10'
            result['7.1'].versionText == '7.1.0'
    }

    void 'latestStablePerMinorLine excludes pre-releases'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
  - version: 7.1.0-RC1
  - version: 7.1.0
'''.stripIndent())

        when:
            Map<String, ReleaseVersion> result = SiteMap.latestStablePerMinorLine(releases)

        then:
            result['7.1'].versionText == '7.1.0'
            !result.values()*.versionText.any { it.contains('RC') }
    }

    void 'highestStablePerMajor returns one entry per major'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 6.2.3
  - version: 7.0.0
  - version: 7.0.10
  - version: 7.1.0
'''.stripIndent())

        when:
            Map<Integer, ReleaseVersion> result = SiteMap.highestStablePerMajor(releases)

        then:
            result.keySet() as List == [7, 6]
            result[7].versionText == '7.1.0'
            result[6].versionText == '6.2.3'
    }

    void 'latestPreReleasePerMajor includes a pre-release that has not been superseded by stable'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
  - version: 7.0.10
  - version: 7.1.0-RC1
'''.stripIndent())

        when:
            Map<Integer, ReleaseVersion> result = SiteMap.latestPreReleasePerMajor(releases)

        then:
            result.containsKey(7)
            result[7].versionText == '7.1.0-RC1'
    }

    void 'latestPreReleasePerMajor suppresses a pre-release once stable has shipped at or above it'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0-RC1
  - version: 7.1.0
'''.stripIndent())

        when:
            Map<Integer, ReleaseVersion> result = SiteMap.latestPreReleasePerMajor(releases)

        then:
            !result.containsKey(7)
    }

    void 'latestPreReleasePerMajor exposes a brand new majors first M/RC even when no stable exists for that major'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0
  - version: 8.0.0-M1
'''.stripIndent())

        when:
            Map<Integer, ReleaseVersion> result = SiteMap.latestPreReleasePerMajor(releases)

        then:
            result.containsKey(8)
            result[8].versionText == '8.0.0-M1'
    }

    void 'activeMinorLines today (highest major has 2 minor lines) returns just those lines'() {

        given: 'today: 7.0.x line plus 7.1.x line shipped, no 8.x stable yet'
            File releases = releasesFile('''
coreReleases:
  - version: 6.2.3
  - version: 7.0.0
  - version: 7.0.10
  - version: 7.1.0
'''.stripIndent())

        when:
            List<String> lines = SiteMap.activeMinorLines(releases)

        then:
            lines == ['7.1', '7.0']
    }

    void 'activeMinorLines after 8.0.0 ships pulls in the previous majors lines so we keep at least two cards'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.10
  - version: 7.1.0
  - version: 8.0.0
'''.stripIndent())

        when:
            List<String> lines = SiteMap.activeMinorLines(releases)

        then:
            lines == ['8.0', '7.1', '7.0']
    }

    void 'activeMinorLines drops the previous majors lines once the new major grows a second minor'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.10
  - version: 7.1.0
  - version: 8.0.0
  - version: 8.1.0
'''.stripIndent())

        when:
            List<String> lines = SiteMap.activeMinorLines(releases)

        then:
            lines == ['8.1', '8.0']
    }

    void 'activeMinorLines returns an empty list when no stable releases exist'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0-M1
  - version: 7.0.0-RC1
'''.stripIndent())

        when:
            List<String> lines = SiteMap.activeMinorLines(releases)

        then:
            lines == []
    }

    void 'companionArtifactsFor returns an empty list for a major with no entry'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
companionArtifacts:
  '7':
    - artifactId: grails-redis
      version: '5.0.1'
      mirrorDirectory: redis
      releaseNotesRepo: apache/grails-redis
      displayName: Grails Redis Plugin
'''.stripIndent())

        expect:
            SiteMap.companionArtifactsFor(releases, 8) == []
            SiteMap.companionArtifactsFor(releases, 6) == []
    }

    void 'companionArtifactsFor returns the parsed CompanionArtifact list for a populated major'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
companionArtifacts:
  '7':
    - artifactId: grails-redis
      version: '5.0.1'
      mirrorDirectory: redis
      releaseNotesRepo: apache/grails-redis
      displayName: Grails Redis Plugin
    - artifactId: grails-quartz
      version: '4.0.1'
      mirrorDirectory: quartz
      releaseNotesRepo: apache/grails-quartz
      displayName: Grails Quartz Plugin
'''.stripIndent())

        when:
            List<CompanionArtifact> result = SiteMap.companionArtifactsFor(releases, 7)

        then:
            result.size() == 2
            result[0].artifactId == 'grails-redis'
            result[0].version == '5.0.1'
            result[0].mirrorDirectory == 'redis'
            result[0].releaseNotesRepo == 'apache/grails-redis'
            result[0].displayName == 'Grails Redis Plugin'
            result[1].artifactId == 'grails-quartz'
    }

    void 'tools returns an empty list when no tools section exists'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
'''.stripIndent())

        expect:
            SiteMap.tools(releases) == []
    }

    void 'tools returns the parsed tool entries in file order'() {

        given:
            File releases = releasesFile('''
tools:
  - artifactId: grails-intellij-plugin
    version: '262.1.1'
    mirrorDirectory: intellij
    releaseNotesRepo: apache/grails-intellij-plugin
    displayName: Grails IntelliJ Plugin
coreReleases:
  - version: 7.0.0
'''.stripIndent())

        when:
            List<CompanionArtifact> result = SiteMap.tools(releases)

        then:
            result.size() == 1
            result[0].artifactId == 'grails-intellij-plugin'
            result[0].version == '262.1.1'
            result[0].mirrorDirectory == 'intellij'
            result[0].releaseNotesRepo == 'apache/grails-intellij-plugin'
            result[0].displayName == 'Grails IntelliJ Plugin'
    }

    void 'orphanCompanionMajors returns an empty list when no companionArtifacts section exists'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
  - version: 7.1.0
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionMajors(releases) == []
    }

    void 'orphanCompanionMajors returns an empty list when every companion major has a stable core release'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.0.0
  - version: 7.1.0
companionArtifacts:
  '7':
    - artifactId: grails-redis
      version: '5.0.1'
      mirrorDirectory: redis
      releaseNotesRepo: apache/grails-redis
      displayName: Grails Redis Plugin
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionMajors(releases) == []
    }

    void 'orphanCompanionMajors returns an empty list when the companion major has only a pre-release in coreReleases'() {

        given: 'a companion major that is also represented by a milestone in coreReleases'
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0
  - version: 8.0.0-M1
companionArtifacts:
  '8':
    - artifactId: grails-publish
      version: '1.0.0-M1'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
'''.stripIndent())

        expect: 'the companion is not orphan because the existing pre-release card will pick it up'
            SiteMap.orphanCompanionMajors(releases) == []
    }

    void 'orphanCompanionMajors returns the major when companions exist but no core release of any kind exists for that major'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0
companionArtifacts:
  '7':
    - artifactId: grails-redis
      version: '5.0.1'
      mirrorDirectory: redis
      releaseNotesRepo: apache/grails-redis
      displayName: Grails Redis Plugin
  '8':
    - artifactId: grails-publish
      version: '1.0.0-M1'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionMajors(releases) == [8]
    }

    void 'orphanCompanionMajors returns multiple majors in descending order'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0
companionArtifacts:
  '8':
    - artifactId: grails-publish
      version: '1.0.0-M1'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
  '9':
    - artifactId: grails-experimental
      version: '0.1.0'
      mirrorDirectory: experimental
      releaseNotesRepo: apache/grails-experimental
      displayName: Grails Experimental Plugin
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionMajors(releases) == [9, 8]
    }

    void 'orphanCompanionMajors skips majors whose companion list is empty'() {

        given:
            File releases = releasesFile('''
coreReleases:
  - version: 7.1.0
companionArtifacts:
  '8': []
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionMajors(releases) == []
    }

    void 'versions accepts the legacy releases: key during the migration window'() {

        given:
            File releases = releasesFile('''
releases:
  - version: 7.0.0
  - version: 7.1.0
'''.stripIndent())

        when:
            List<ReleaseVersion> result = SiteMap.versions(releases)

        then:
            result*.versionText == ['7.0.0', '7.1.0']
    }

    void 'companionArtifactsFor merges major and minor entries and scopes minor entries to their minor line'() {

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
            List<CompanionArtifact> for80 = SiteMap.companionArtifactsFor(releases, ReleaseVersion.build('8.0.1'))
            List<CompanionArtifact> for81 = SiteMap.companionArtifactsFor(releases, ReleaseVersion.build('8.1.0'))

        then:
            for80*.artifactId == ['grails-publish', 'grails-micronaut']
            for80[1].version == '8.0.0'
            for80[1].mirrorDirectory == 'micronaut'
            for81*.artifactId == ['grails-publish']
    }

    void 'companionArtifactsFor lets a minor-line entry override the same artifactId from the major block'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  '8':
    - artifactId: grails-publish
      version: '1.0.0'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
  '8.1':
    - artifactId: grails-publish
      version: '1.1.0'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
coreReleases:
  - version: 8.0.1
  - version: 8.1.0
'''.stripIndent())

        when:
            List<CompanionArtifact> for80 = SiteMap.companionArtifactsFor(releases, 8, 0)
            List<CompanionArtifact> for81 = SiteMap.companionArtifactsFor(releases, 8, 1)

        then:
            for80.size() == 1
            for80[0].version == '1.0.0'
            for81.size() == 1
            for81[0].version == '1.1.0'
    }

    void 'orphanCompanionLines detects upcoming minor and major keys without crashing orphanCompanionMajors'() {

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
  '8.1':
    - artifactId: grails-micronaut
      version: '8.1.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
  '9':
    - artifactId: grails-publish
      version: '2.0.0-M1'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
coreReleases:
  - version: 8.0.1
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionLines(releases) == ['9', '8.1']
            SiteMap.orphanCompanionMajors(releases) == [9]
    }

    void 'orphanCompanionLines clears a minor key once a matching core pre-release ships'() {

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
  - version: 8.1.0-M1
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionLines(releases) == []
    }

    void 'orphanCompanionLines keeps a shadowed prerelease minor line discoverable when a higher prerelease exists'() {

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

        expect: '8.2 is rendered on the major-8 prerelease card while shadowed 8.1 stays surfaced as an orphan'
            SiteMap.orphanCompanionLines(releases) == ['8.1']
    }

    void 'orphanCompanionLines sorts numerically for 8.10 vs 8.2 and handles mixed major and minor keys'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  '8.2':
    - artifactId: grails-micronaut
      version: '8.2.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
  '8.10':
    - artifactId: grails-micronaut
      version: '8.10.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
  '9':
    - artifactId: grails-publish
      version: '2.0.0-M1'
      mirrorDirectory: grails-publish
      releaseNotesRepo: apache/grails-gradle-publish
      displayName: Grails Publish Gradle Plugin
  '9.0':
    - artifactId: grails-micronaut
      version: '9.0.0-M1'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
coreReleases:
  - version: 8.0.1
'''.stripIndent())

        expect:
            SiteMap.orphanCompanionLines(releases) == ['9.0', '9', '8.10', '8.2']
    }

    void 'companionArtifactsFor rejects unquoted numeric keys so 8.10 cannot silently coerce to 8.1'() {

        given:
            File releases = releasesFile('''
companionArtifacts:
  8.10:
    - artifactId: grails-micronaut
      version: '8.10.0'
      mirrorDirectory: micronaut
      releaseNotesRepo: apache/grails-micronaut
      displayName: Grails Micronaut Plugin
coreReleases:
  - version: 8.10.0
'''.stripIndent())

        when:
            SiteMap.companionArtifactsFor(releases, 8, 10)

        then:
            IllegalArgumentException ex = thrown()
            ex.message.contains('must be a quoted string')
    }
}
