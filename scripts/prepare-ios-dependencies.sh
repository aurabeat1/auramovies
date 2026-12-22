#!/usr/bin/env bash

set -euo pipefail

repository_root="$(cd "$(dirname "$0")/.." && pwd -P)"
engine_version=0.1.8
engine_checksum=371a172b5d1600a1b1e89c4c72e19c33db10fce9722b50c1b1f82c7711674a6b
engine_root="${AURAMOVIES_ENGINE_ROOT:-${repository_root}/../auramovies-engine}"
engine_framework="${engine_root}/platform/apple/AuramoviesEngine.xcframework"

if [[ ! -f "${repository_root}/MPVKit/Package.swift" ]]; then
    if git -C "${repository_root}" ls-files --stage MPVKit | grep -q .; then
        git -C "${repository_root}" submodule update --init --depth 1 MPVKit
    else
        rm -rf "${repository_root}/MPVKit"
        git clone --depth 1 --branch Nuvio https://github.com/NuvioMedia/MPVKit.git "${repository_root}/MPVKit"
    fi
fi

# The Usenet engine as a static library (iOS apps cannot start its Android sidecar process).
usenet_engine_tag=usenet-ios-cbd2eff07c6471de
usenet_engine_checksum=95110b24042b505b1a6fd5c3d228c584d5755eccffdf5a8ca4726358a4e78ad7
usenet_engine_repository="${AURAMOVIES_USENET_ENGINE_REPOSITORY:-NuvioMedia/nuvio-usenet-engine}"
usenet_framework="${repository_root}/../auramovies-usenet-engine/build/ios/AuramoviesUsenet.xcframework"

prepare_usenet_engine() {
    if [[ -f "${usenet_framework}/Info.plist" ]]; then
        return 0
    fi
    local temporary
    temporary="$(mktemp -d "${TMPDIR:-/tmp}/auramovies-usenet-engine.XXXXXX")"
    local archive="${temporary}/NuvioUsenet.xcframework.zip"
    curl --fail --location --retry 5 --retry-all-errors --silent --show-error         --output "${archive}"         "https://github.com/${usenet_engine_repository}/releases/download/${usenet_engine_tag}/NuvioUsenet.xcframework.zip"
    if [[ "$(shasum -a 256 "${archive}" | awk '{print $1}')" != "${usenet_engine_checksum}" ]]; then
        echo "Usenet engine Apple package checksum mismatch." >&2
        rm -rf "${temporary}"
        return 1
    fi
    unzip -q "${archive}" -d "${temporary}/extracted"
    if [[ ! -f "${temporary}/extracted/NuvioUsenet.xcframework/ios-arm64/libnuvio_usenet.a" ]]; then
        echo "Usenet engine Apple package does not contain the iOS arm64 library." >&2
        rm -rf "${temporary}"
        return 1
    fi
    mkdir -p "$(dirname "${usenet_framework}")"
    ditto "${temporary}/extracted/NuvioUsenet.xcframework" "${usenet_framework}"
    rm -rf "${temporary}"
}

prepare_usenet_engine

if [[ -f "${engine_framework}/Info.plist" ]]; then
    exit 0
fi

temporary_directory="$(mktemp -d "${TMPDIR:-/tmp}/auramovies-ios-dependencies.XXXXXX")"
trap 'rm -rf "${temporary_directory}"' EXIT

archive="${temporary_directory}/nuvio-engine-apple-${engine_version}.zip"
curl --fail --location --retry 5 --retry-all-errors --silent --show-error \
    --output "${archive}" \
    "https://github.com/NuvioMedia/nuvio-engine/releases/download/v${engine_version}/nuvio-engine-apple-${engine_version}.zip"

actual_checksum="$(shasum -a 256 "${archive}" | awk '{print $1}')"
if [[ "${actual_checksum}" != "${engine_checksum}" ]]; then
    echo "Auramovies Engine Apple package checksum mismatch." >&2
    exit 1
fi

extraction_root="${temporary_directory}/extracted"
mkdir -p "${extraction_root}"
unzip -q "${archive}" -d "${extraction_root}"
source_framework="$(find "${extraction_root}" -type d -name NuvioEngine.xcframework -print -quit)"
if [[ -z "${source_framework}" || ! -f "${source_framework}/Info.plist" ]]; then
    echo "Auramovies Engine Apple package does not contain NuvioEngine.xcframework." >&2
    exit 1
fi
if [[ ! -f "${source_framework}/ios-arm64/libCNuvioEngine.a" ]]; then
    echo "Auramovies Engine Apple package does not contain the iOS arm64 library." >&2
    exit 1
fi

mkdir -p "$(dirname "${engine_framework}")"
ditto "${source_framework}" "${engine_framework}"
