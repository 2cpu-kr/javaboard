/** Tailwind CSS 3.4.17 build for the public and member pages (scripts/build-admin-css.sh). Admin pages have their own. */
module.exports = {
    content: [
        './src/main/resources/templates/**/*.html',
        '!./src/main/resources/templates/admin/**',
        './src/main/resources/static/site-ui/**/*.js',
    ],
    theme: {
        extend: {},
    },
    plugins: [],
};
