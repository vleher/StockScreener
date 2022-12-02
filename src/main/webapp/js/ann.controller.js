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
stockApplication.controller("ANNController", ANNController);

function ANNController(dataService, $routeParams) {
  const vm = this;
  var result = {};
  vm.totalRoi = 0.0;
  vm.maxRoi = 0.0;

  vm.getAnnResults = function () {
    dataService.getData('/ann/all').then(
        function (response) {
          vm.result = response.data;
          console.log("Result : ", vm.result);
        });
  };

  vm.getAnnResults();
}
