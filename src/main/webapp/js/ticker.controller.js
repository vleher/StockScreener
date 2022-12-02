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
stockApplication.controller("TickerController", TickerController);

function TickerController(dataService) {
  const vm = this;
  var tickers = {};
  var corrstatus = {};

  vm.getAllTickers = function () {
    dataService.getData('/update/all').then(function (response) {
      vm.tickers = response.data;
    });
  };

  vm.getAllCorrStatus = function () {
    dataService.getData('/corrstatus/all').then(function (response) {
      vm.corrstatus = response.data;
    });
  };

  vm.getAllTickers();
}
