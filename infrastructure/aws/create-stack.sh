#!/bin/bash
# Creates or updates the nethelt stack in the default VPC. Needs administrator credentials.
set -euo pipefail
cd "$(dirname "$0")"

region=${AWS_REGION:-eu-central-1}
stack=nethelt
parameters=()

if ! aws cloudformation describe-stacks --region "$region" --stack-name "$stack" >/dev/null 2>&1; then
  vpc=$(aws ec2 describe-vpcs --region "$region" --filters Name=is-default,Values=true \
    --query 'Vpcs[0].VpcId' --output text)
  subnet=$(aws ec2 describe-subnets --region "$region" \
    --filters Name=vpc-id,Values="$vpc" Name=default-for-az,Values=true Name=availability-zone,Values="${region}a" \
    --query 'Subnets[0].SubnetId' --output text)
  ami=$(aws ssm get-parameter --region "$region" \
    --name /aws/service/canonical/ubuntu/server/24.04/stable/current/arm64/hvm/ebs-gp3/ami-id \
    --query Parameter.Value --output text)
  parameters=(--parameter-overrides "VpcId=$vpc" "SubnetId=$subnet" "AmiId=$ami")
fi

aws cloudformation deploy --region "$region" --stack-name "$stack" --template-file cloudformation.yaml \
  --capabilities CAPABILITY_NAMED_IAM "${parameters[@]}"

aws cloudformation describe-stacks --region "$region" --stack-name "$stack" \
  --query 'Stacks[0].Outputs[].[OutputKey,OutputValue]' --output table
