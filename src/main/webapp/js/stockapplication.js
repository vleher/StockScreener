var stockApplication = angular.module('StockApplication',
    ['ngSanitize', 'ngRoute', 'chart.js']);

stockApplication.config(function ($routeProvider) {
  $routeProvider
  .when("/", {
    templateUrl: "templates/dashboard.html"
  })
  .when("/ticker/:symbol/chart", {
    templateUrl: "templates/ticker.html"
  })
  .when("/metrics", {
    templateUrl: "templates/metrics.html"
  })
  .when("/status", {
    templateUrl: "templates/status.html"
  });
});

stockApplication.service('dataService',
    function ($http) {
      var cxtpath = '/stock';
      // A Data service to get and post json to the server
      this.getData = function (url) {
        console.log('Getting URL ', url);
        return $http.get(cxtpath + url);
      };
      this.postData = function (postUrl, model) {
        console.log("Submitting Data", model);
        return $http({
          method: 'POST',
          url: cxtpath + postUrl,
          data: model
        });
      };
    });
