package dev.casteels.site;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {

    @Test
    void featurePackagesHaveNoCycles() {
        // Maven's compiled application classes only: test classes and Quarkus-generated
        // resolvers/proxies (packaged separately by augmentation) are not application dependencies.
        var application = new ClassFileImporter().importPath(Path.of("target/classes/dev/casteels/site"));

        slices().matching("dev.casteels.site.(*)..")
                .should().beFreeOfCycles()
                .because("feature packages must collaborate without circular dependencies")
                .check(application);
    }
}
