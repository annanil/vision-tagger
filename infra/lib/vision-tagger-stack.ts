import * as cdk from 'aws-cdk-lib';
import {Construct} from 'constructs';
import * as s3 from 'aws-cdk-lib/aws-s3';
import * as dynamodb from 'aws-cdk-lib/aws-dynamodb';

export class VisionTaggerStack extends cdk.Stack {
  constructor(scope: Construct, id: string, props?: cdk.StackProps) {
    super(scope, id, props);

    // S3 Bucket
    const bucket = new s3.Bucket(this, 'VisionTaggerBucket', {
      bucketName: 'visiontagger-uploads',
      blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL, // no public access — presigned URLs only
      removalPolicy: cdk.RemovalPolicy.DESTROY, // allows `cdk destroy` to delete it
      autoDeleteObjects: true, // empties bucket before deleting
    });

    // DynamoDB Table
    const table = new dynamodb.TableV2(this, 'VisionTaggerTable', {
      tableName: 'visiontagger-results',
      partitionKey: { name: "userId", type: dynamodb.AttributeType.STRING},
      sortKey: { name: "imageId", type: dynamodb.AttributeType.STRING },
      billing: dynamodb.Billing.onDemand(),
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });

    // Outputs
    new cdk.CfnOutput(this, 'BucketName', {
      value: bucket.bucketName,
      description: 'Put this in application.properties-aws.s3.bucket'
    });
    new cdk.CfnOutput(this, 'TableName', {
      value: table.tableName,
      description: 'DynamoDB table name used by DynamoDBService'
    });
    new cdk.CfnOutput(this, 'Region', {
      value: this.region,
      description: 'Put this in application.properties-aws.region'
    });
  }
}
