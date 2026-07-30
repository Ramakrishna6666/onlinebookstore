const gulp = require('gulp');
const cleanCSS = require('gulp-clean-css');
const rename = require('gulp-rename');
const sourcemaps = require('gulp-sourcemaps');

// Paths configuration
const paths = {
  css: {
    src: 'WebContent/**/*.css',
    dest: 'target/onlinebookstore',
    exclude: '!WebContent/**/*.min.css'
  }
};

// Minify CSS task
function minifyCSS() {
  return gulp.src([paths.css.src, paths.css.exclude])
    .pipe(sourcemaps.init())
    .pipe(cleanCSS({
      level: {
        1: {
          all: true,
          normalizeUrls: false
        },
        2: {
          restructureRules: true,
          removeUnusedAtRules: true,
          mergeMedia: true,
          mergeIntoShorthands: true,
          mergeNonAdjacentRules: true,
          mergeSemantically: false,
          overrideProperties: true,
          removeEmpty: true,
          reduceNonAdjacentRules: true,
          removeDuplicateFontRules: true,
          removeDuplicateMediaBlocks: true,
          removeDuplicateRules: true,
          removeUnusedAtRules: false,
          restructureRules: false
        }
      },
      compatibility: 'ie9',
      format: false,
      inline: ['none']
    }))
    .pipe(rename({ suffix: '.min' }))
    .pipe(sourcemaps.write('.'))
    .pipe(gulp.dest(paths.css.dest));
}

// Watch CSS files for changes
function watchCSS() {
  gulp.watch(paths.css.src, minifyCSS);
}

// Copy original CSS files
function copyCSS() {
  return gulp.src([paths.css.src, paths.css.exclude])
    .pipe(gulp.dest(paths.css.dest));
}

// Azure deployment task
function azureDeploy(done) {
  const { exec } = require('child_process');
  const storageAccount = process.env.AZURE_STORAGE_ACCOUNT;
  
  if (!storageAccount) {
    console.error('Error: AZURE_STORAGE_ACCOUNT environment variable not set');
    done(new Error('Missing Azure Storage Account'));
    return;
  }

  const command = `az storage blob upload-batch --account-name ${storageAccount} --destination static-assets --source target/onlinebookstore --pattern "*.min.css" --content-type "text/css" --content-cache-control "public, max-age=31536000, immutable" --overwrite true`;
  
  exec(command, (error, stdout, stderr) => {
    if (error) {
      console.error(`Error: ${error.message}`);
      done(error);
      return;
    }
    if (stderr) {
      console.error(`stderr: ${stderr}`);
    }
    console.log(`stdout: ${stdout}`);
    console.log('CSS files uploaded to Azure Blob Storage successfully');
    done();
  });
}

// Purge Azure Front Door CDN cache
function azureCDNPurge(done) {
  const { exec } = require('child_process');
  const resourceGroup = process.env.AZURE_RESOURCE_GROUP;
  const frontDoorProfile = process.env.AZURE_FRONTDOOR_PROFILE;
  const frontDoorEndpoint = process.env.AZURE_FRONTDOOR_ENDPOINT;
  
  if (!resourceGroup || !frontDoorProfile || !frontDoorEndpoint) {
    console.error('Error: Azure Front Door environment variables not set');
    done(new Error('Missing Azure Front Door configuration'));
    return;
  }

  const command = `az afd endpoint purge --resource-group ${resourceGroup} --profile-name ${frontDoorProfile} --endpoint-name ${frontDoorEndpoint} --content-paths "/*.css" "/*.min.css"`;
  
  exec(command, (error, stdout, stderr) => {
    if (error) {
      console.error(`Error: ${error.message}`);
      done(error);
      return;
    }
    if (stderr) {
      console.error(`stderr: ${stderr}`);
    }
    console.log(`stdout: ${stdout}`);
    console.log('Azure Front Door CDN cache purged successfully');
    done();
  });
}

// Export tasks
exports.minifyCSS = minifyCSS;
exports.copyCSS = copyCSS;
exports.watchCSS = watchCSS;
exports.azureDeploy = azureDeploy;
exports.azureCDNPurge = azureCDNPurge;

// Build task (minify CSS)
exports.build = gulp.series(minifyCSS);

// Full deployment task (build + deploy + purge CDN)
exports.deploy = gulp.series(minifyCSS, azureDeploy, azureCDNPurge);

// Watch task
exports.watch = gulp.series(minifyCSS, watchCSS);

// Default task
exports.default = exports.build;
