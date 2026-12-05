/** Tailwind CSS 3.4.17 build for the public and member pages (scripts/build-admin-css.sh). Admin pages have their own. */
module.exports = {
    content: [
        './src/main/resources/templates/**/*.html',
        '!./src/main/resources/templates/admin/**',
        './src/main/resources/static/site-ui/**/*.js',
        // The editor bundle is library code; its own classes are written out in src/main/tailwind/site.css.
        '!./src/main/resources/static/site-ui/editor.js',
    ],
    theme: {
        extend: {},
    },
    plugins: [],
};
