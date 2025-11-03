#!/bin/bash

# Update package declarations in Java files
find . -type f -name "*.java" -exec sed -i 's/package com\.windsurf\.oms/package com.multipurpose.oms/g' {} \;

# Update imports in Java files
find . -type f -name "*.java" -exec sed -i 's/import com\.windsurf\.oms/import com.multipurpose.oms/g' {} \;

# Update package in pom.xml
sed -i 's/<groupId>com.windsurf<\/groupId>/<groupId>com.multipurpose<\/groupId>/g' pom.xml

# Update application properties
find . -name "application*.yml" -o -name "application*.properties" | xargs sed -i 's/com\.windsurf\.oms/com.multipurpose.oms/g'

echo "Package names updated from com.windsurf.oms to com.multipurpose.oms"
