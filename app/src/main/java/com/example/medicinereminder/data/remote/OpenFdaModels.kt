package com.example.medicinereminder.data.remote

// Mirrors only the fields of the openFDA drug/label response we actually use -
// https://open.fda.gov/apis/drug/label/ returns far more than this.

data class OpenFdaResponse(
    val results: List<OpenFdaResult>?
)

data class OpenFdaResult(
    val openfda: OpenFdaMeta?,
    val purpose: List<String>?,
    val indications_and_usage: List<String>?
)

data class OpenFdaMeta(
    val brand_name: List<String>?,
    val generic_name: List<String>?,
    val substance_name: List<String>?
)
