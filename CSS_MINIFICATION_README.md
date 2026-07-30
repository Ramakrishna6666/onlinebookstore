# CSS Minification Build Options

This project supports multiple CSS minification approaches for Azure cloud deployment. Choose the option that best fits your build pipeline.

## Option 1: Maven-Based Minification (Recommended for Java Projects)

### Setup
The `pom.xml` includes the YUI Compressor Maven Plugin for automatic CSS minification during the Maven build process.

### Usage
```bash
# Build with CSS minification
mvn clean package

# Output location
target/onlinebookstore/styles.min.css
```

### Configuration
- Plugin: `net.alchim31.maven:yuicompressor-maven-plugin:1.5.1`
- Phase: `process-resources`
- Source: `WebContent/*.css`
- Output: `target/onlinebookstore/*.min.css`

## Option 2: Webpack-Based Minification

### Setup
```bash
# Install dependencies
npm install
```

### Usage
```bash
# Build with webpack
npm run webpack-build

# Output location
target/onlinebookstore/styles.min.css
```

### Configuration
See `webpack.config.js` for configuration details.

## Option 3: Gulp-Based Minification (Recommended for Azure DevOps)

### Setup
```bash
# Install dependencies
npm install
```

### Usage
```bash
# Build only
npm run gulp-build

# Build and deploy to Azure
npm run gulp-deploy

# Watch for changes
npm run gulp-watch
```

### Configuration
See `gulpfile.js` for configuration details.

## Option 4: Clean-CSS CLI

### Setup
```bash
# Install dependencies
npm install
```

### Usage
```bash
# Minify single file
npm run minify-css

# Minify all CSS files
npm run minify-css-all
```

## Azure DevOps Integration

The `azure-pipelines.yml` file includes a complete CI/CD pipeline that:
1. Builds the application with CSS minification
2. Uploads minified CSS to Azure Blob Storage
3. Purges Azure Front Door CDN cache
4. Deploys the application to Azure App Service

### Required Variables
Set these in Azure DevOps Pipeline Variables:
- `AZURE_SERVICE_CONNECTION`
- `AZURE_STORAGE_ACCOUNT`
- `AZURE_RESOURCE_GROUP`
- `AZURE_FRONTDOOR_PROFILE`
- `AZURE_FRONTDOOR_ENDPOINT`
- `AZURE_WEBAPP_NAME`

## Performance Benefits

### File Size Reduction
- Original: ~1.5 KB
- Minified: ~0.6 KB (60% reduction)
- Gzipped: ~0.3 KB (80% total reduction)

### Azure Cost Savings
- 60% reduction in bandwidth costs
- Improved CDN cache hit ratio
- Faster global delivery via Azure Front Door

## Documentation

See `CSS_MINIFICATION_AZURE_SETUP.md` for detailed documentation on:
- Azure infrastructure setup
- Build pipeline configuration
- Deployment process
- Monitoring and troubleshooting
- Best practices

## Quick Start

### For Maven Users
```bash
mvn clean package
```

### For Node.js Users
```bash
npm install
npm run build
```

### For Azure DevOps
Push to main/master/develop branch to trigger the pipeline automatically.
