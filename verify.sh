#!/bin/bash

echo "=========================================="
echo "MarketPulse Project Verification"
echo "=========================================="
echo ""

# Check Java files
JAVA_COUNT=$(find src -name "*.java" | wc -l | tr -d ' ')
echo "✓ Java files: $JAVA_COUNT"

# Check configuration files
echo "✓ Configuration files:"
[ -f pom.xml ] && echo "  - pom.xml"
[ -f src/main/resources/application.yaml ] && echo "  - application.yaml"
[ -f src/main/resources/logback-spring.xml ] && echo "  - logback-spring.xml"
[ -f docker-compose.yml ] && echo "  - docker-compose.yml"
[ -f Dockerfile ] && echo "  - Dockerfile"

# Check documentation
echo "✓ Documentation:"
[ -f README.md ] && echo "  - README.md"
[ -f QUICKSTART.md ] && echo "  - QUICKSTART.md"
[ -f PROJECT_SUMMARY.md ] && echo "  - PROJECT_SUMMARY.md"
[ -f STRUCTURE.md ] && echo "  - STRUCTURE.md"
[ -f docs/TESTING.md ] && echo "  - TESTING.md"
[ -f GENERATION_SUMMARY.md ] && echo "  - GENERATION_SUMMARY.md"

# Check test scripts
echo "✓ Test scripts:"
[ -f scripts/test-producer.py ] && echo "  - test-producer.py"
[ -f scripts/test-client.html ] && echo "  - test-client.html"

# Check database
echo "✓ Database:"
[ -f docs/schema.sql ] && echo "  - schema.sql"

echo ""
echo "=========================================="
echo "Project Structure Verification Complete!"
echo "=========================================="
echo ""
echo "Next steps:"
echo "1. Build: mvn clean package -DskipTests"
echo "2. Start infrastructure: docker-compose up -d"
echo "3. Run: java -jar target/marketpulse-1.0.0-SNAPSHOT.jar"
echo "4. Test: open scripts/test-client.html"
echo ""
echo "For detailed instructions, see QUICKSTART.md"
