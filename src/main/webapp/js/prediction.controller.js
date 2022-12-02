/*
 *  Copyright 2020 viswadas leher <vleher@gmail.com>.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */
stockApplication.controller("PredictionController", PredictionController);

function PredictionController(dataService, $routeParams) {
  const vm = this;
  var predictions = {};
  vm.options = {
    aspectRatio: 5.6,
    width: 1400,
    height: 250,
    legend: {display: true}
  };
  vm.datasetOverride = [{fill: false}, {hidden: true, fill: false},
    {hidden: true, fill: false},
    {hidden: true, fill: false}, {fill: false}];
  vm.colors = ['#b2182b', '#999999', '#ef8a62', '#67a9ff', '#2166ac'];

  vm.getTickerPredictions = function (ticker) {
    dataService.getData('/predict/' + ticker + "/chart").then(
        function (response) {
          vm.predictions = response.data;
        });
  };
  vm.getTickerPredictions($routeParams.symbol);
}
